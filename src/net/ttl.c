/* TTL fix: eBPF TC ingress (primary, works on stock GKI kernels without
 * CONFIG_NETFILTER_XT_TARGET_HL) with iptables mangle TTL/HL as fallback.
 * Copyright (C) 2026 ravindu644 <droidcasts@protonmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later */
#include "internal.h"
#include "net/net.h"

#include <arpa/inet.h>
#include <errno.h>
#include <linux/bpf.h>
#include <linux/if_arp.h>
#include <linux/if_ether.h>
#include <linux/pkt_cls.h>
#include <linux/pkt_sched.h>
#include <net/if.h>
#include <stddef.h>
#include <stdint.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/socket.h>
#include <sys/syscall.h>
#include <unistd.h>

#include "core/core.h"
#include "net/ipt/ipt.h"

#ifndef __NR_bpf
#if defined(__aarch64__)
#define __NR_bpf 280
#elif defined(__arm__)
#define __NR_bpf 386
#elif defined(__x86_64__)
#define __NR_bpf 321
#endif
#endif

/* Set to 65 at ingress so the kernel's routing decrement leaves packets with
 * TTL / hop limit 64 on the wire. */
#define TTL_INGRESS 65
/* What the upstream filter raises TTL 1 to: what a fresh packet starts with. */
#define TTL_UP 64

/* Unique prio and handle well above netd's (1..20), so we never collide with
 * Android's own clsact filters and ttl_clear removes only ours. */
#define VAP_TC_PRIO 0x5641u
#define VAP_TC_HANDLE 0x56415054u
#define VAP_TC_PROBE_HANDLE 0x56415050u
#define VAP_TC_UP_HANDLE 0x56415055u
#define VAP_TC_PARENT TC_H_MAKE(TC_H_CLSACT, TC_H_MIN_INGRESS)

/* Stack slot for the copied IPv4 (20 B) or IPv6 (40 B) header, plus 1 byte
 * below it for the ICMPv6 type when hop_limit == 255. */
#define HDR_OFF (-40)
#define ICMP_TYPE_OFF (-44)

#define INSN(c, d, s, o, i)                                                    \
  ((struct bpf_insn){                                                          \
      .code = (uint8_t)(c),                                                    \
      .dst_reg = (uint8_t)(d),                                                 \
      .src_reg = (uint8_t)(s),                                                 \
      .off = (int16_t)(o),                                                     \
      .imm = (int32_t)(i),                                                     \
  })

#define BPF_MOV64_REG(d, s) INSN(BPF_ALU64 | BPF_MOV | BPF_X, d, s, 0, 0)
#define BPF_MOV64_IMM(d, i) INSN(BPF_ALU64 | BPF_MOV | BPF_K, d, 0, 0, i)
#define BPF_ALU32_IMM(op, d, i) INSN(BPF_ALU | (op) | BPF_K, d, 0, 0, i)
#define BPF_ALU64_IMM(op, d, i) INSN(BPF_ALU64 | (op) | BPF_K, d, 0, 0, i)
#define BPF_LDX_MEM(sz, d, s, o) INSN(BPF_LDX | (sz) | BPF_MEM, d, s, o, 0)
#define BPF_ST_MEM(sz, d, o, i) INSN(BPF_ST | (sz) | BPF_MEM, d, 0, o, i)
#define BPF_JMP_IMM(op, d, i, o) INSN(BPF_JMP | (op) | BPF_K, d, 0, o, i)
#define BPF_JMP_A(o) INSN(BPF_JMP | BPF_JA, 0, 0, o, 0)
#define BPF_EMIT_CALL(fn) INSN(BPF_JMP | BPF_CALL, 0, 0, 0, fn)
#define BPF_EXIT_INSN() INSN(BPF_JMP | BPF_EXIT, 0, 0, 0, 0)

struct bpf_prog_buf {
  struct bpf_insn insns[128];
  size_t outs[32];
  size_t n, nouts;
};

static size_t emit(struct bpf_prog_buf *b, struct bpf_insn in) {
  if (b->n < sizeof(b->insns) / sizeof(b->insns[0]))
    b->insns[b->n] = in;
  return b->n++;
}

static void jump_out(struct bpf_prog_buf *b, struct bpf_insn in) {
  size_t at = emit(b, in);
  if (b->nouts < sizeof(b->outs) / sizeof(b->outs[0]))
    b->outs[b->nouts++] = at;
}

static void patch(struct bpf_prog_buf *b, size_t at, size_t target) {
  if (at < sizeof(b->insns) / sizeof(b->insns[0]))
    b->insns[at].off = (int16_t)(target - at - 1);
}

/* Copy the len-byte IP header at l2 onto the stack, out on a short packet;
 * one helper call that also handles non-linear skbs. r6 holds the skb. */
static void emit_load_hdr(struct bpf_prog_buf *b, int l2, int len) {
  emit(b, BPF_MOV64_REG(BPF_REG_1, BPF_REG_6));
  emit(b, BPF_MOV64_IMM(BPF_REG_2, l2));
  emit(b, BPF_MOV64_REG(BPF_REG_3, BPF_REG_10));
  emit(b, BPF_ALU64_IMM(BPF_ADD, BPF_REG_3, HDR_OFF));
  emit(b, BPF_MOV64_IMM(BPF_REG_4, len));
  emit(b, BPF_EMIT_CALL(BPF_FUNC_skb_load_bytes));
  jump_out(b, BPF_JMP_IMM(BPF_JNE, BPF_REG_0, 0, 0));
}

/* IPv4 TTL to ttl, the header checksum fixed incrementally. */
static void emit_set_ttl4(struct bpf_prog_buf *b, int l2, int ttl) {
  /* Read old 16-bit [ttl, proto] word, overwrite ttl, read new word for
   * bpf_l3_csum_replace (which only accepts 2 or 4 byte deltas). */
  emit(b, BPF_LDX_MEM(BPF_H, BPF_REG_7, BPF_REG_10, HDR_OFF + 8));
  emit(b, BPF_ST_MEM(BPF_B, BPF_REG_10, HDR_OFF + 8, ttl));
  emit(b, BPF_LDX_MEM(BPF_H, BPF_REG_8, BPF_REG_10, HDR_OFF + 8));

  /* flags=0 on IPv4: bpf_l3_csum_replace updates iph->check without touching
   * skb->csum, and the two equal-and-opposite deltas keep CHECKSUM_COMPLETE
   * intact only when neither updates skb->csum. */
  emit(b, BPF_MOV64_REG(BPF_REG_1, BPF_REG_6));
  emit(b, BPF_MOV64_IMM(BPF_REG_2, l2 + 8));
  emit(b, BPF_MOV64_REG(BPF_REG_3, BPF_REG_10));
  emit(b, BPF_ALU64_IMM(BPF_ADD, BPF_REG_3, HDR_OFF + 8));
  emit(b, BPF_MOV64_IMM(BPF_REG_4, 1));
  emit(b, BPF_MOV64_IMM(BPF_REG_5, 0));
  emit(b, BPF_EMIT_CALL(BPF_FUNC_skb_store_bytes));
  jump_out(b, BPF_JMP_IMM(BPF_JNE, BPF_REG_0, 0, 0));

  emit(b, BPF_MOV64_REG(BPF_REG_1, BPF_REG_6));
  emit(b, BPF_MOV64_IMM(BPF_REG_2, l2 + 10));
  emit(b, BPF_MOV64_REG(BPF_REG_3, BPF_REG_7));
  emit(b, BPF_MOV64_REG(BPF_REG_4, BPF_REG_8));
  emit(b, BPF_MOV64_IMM(BPF_REG_5, 2));
  emit(b, BPF_EMIT_CALL(BPF_FUNC_l3_csum_replace));
}

/* IPv6 hop limit to hl; IPv6 has no header checksum. */
static void emit_set_hl6(struct bpf_prog_buf *b, int l2, int hl) {
  emit(b, BPF_ST_MEM(BPF_B, BPF_REG_10, HDR_OFF + 7, hl));
  emit(b, BPF_MOV64_REG(BPF_REG_1, BPF_REG_6));
  emit(b, BPF_MOV64_IMM(BPF_REG_2, l2 + 7));
  emit(b, BPF_MOV64_REG(BPF_REG_3, BPF_REG_10));
  emit(b, BPF_ALU64_IMM(BPF_ADD, BPF_REG_3, HDR_OFF + 7));
  emit(b, BPF_MOV64_IMM(BPF_REG_4, 1));
  emit(b, BPF_MOV64_IMM(BPF_REG_5, BPF_F_RECOMPUTE_CSUM));
  emit(b, BPF_EMIT_CALL(BPF_FUNC_skb_store_bytes));
}

/* Every exit jump to the end, which lets the packet on; the count, or -1. */
static int finish(struct bpf_prog_buf *b, struct bpf_insn *out,
                  size_t max_insns) {
  size_t out_pc = b->n;
  for (size_t i = 0; i < b->nouts; i++)
    patch(b, b->outs[i], out_pc);
  /* TC_ACT_UNSPEC continues classification to any higher-priority ingress
   * filters instead of short-circuiting them as TC_ACT_OK would. */
  emit(b, BPF_MOV64_IMM(BPF_REG_0, TC_ACT_UNSPEC));
  emit(b, BPF_EXIT_INSN());
  if (b->n > sizeof(b->insns) / sizeof(b->insns[0]) ||
      b->nouts > sizeof(b->outs) / sizeof(b->outs[0]) || b->n > max_insns)
    return -1;
  memcpy(out, b->insns, b->n * sizeof(out[0]));
  return (int)b->n;
}

static int parse_prefix_u32(int family, const char *cidr, uint32_t *net,
                            uint32_t *mask) {
  unsigned char raw[16], m[16];
  int plen, nbytes = family == AF_INET6 ? 16 : 4;
  if (!cidr || !*cidr || !prefix_parse(family, cidr, raw, &plen))
    return -1;
  for (int i = 0; i < nbytes; i++, plen -= 8) {
    m[i] = plen >= 8 ? 0xffu : plen > 0 ? (uint8_t)(0xffu << (8 - plen)) : 0;
    raw[i] &= m[i];
  }
  for (int i = 0; i < nbytes / 4; i++) {
    memcpy(&net[i], raw + i * 4, 4);
    memcpy(&mask[i], m + i * 4, 4);
  }
  return 0;
}

/* Emit a self-contained TC direct-action program (40..90 insns) that sets
 * TTL / hop limit to 65 on forwarded client traffic while leaving local,
 * multicast, broadcast, traceroute (ttl <= 1) and IPv6 NDP (hop limit 255)
 * packets untouched. Returns instruction count, or -1 on bad input. */
int ttl_bpf_build(const char *src4, const char *src6, const char *local6,
                  int l2_off, struct bpf_insn *out, size_t max_insns) {
  uint32_t net4 = 0, mask4 = 0, net6[4] = {0}, mask6[4] = {0};
  uint32_t local6_words[4] = {0};
  bool has4 = src4 && *src4;
  bool has6 = src6 && *src6;
  if ((!has4 && !has6) || l2_off < 0 || l2_off > 64)
    return -1;
  if (has4 && parse_prefix_u32(AF_INET, src4, &net4, &mask4) < 0)
    return -1;
  if (has6 && parse_prefix_u32(AF_INET6, src6, net6, mask6) < 0)
    return -1;
  bool has_local6 = false;
  if (has6 && local6 && *local6) {
    struct in6_addr addr;
    if (inet_pton(AF_INET6, local6, &addr) != 1)
      return -1;
    memcpy(local6_words, &addr, sizeof(local6_words));
    has_local6 = true;
  }

  struct bpf_prog_buf b = {.n = 0, .nouts = 0};
  size_t j_v4 = 0, j_v6 = 0;

  /* r6 = skb, r1 = skb->protocol (network byte order). */
  emit(&b, BPF_MOV64_REG(BPF_REG_6, BPF_REG_1));
  emit(&b, BPF_LDX_MEM(BPF_W, BPF_REG_1, BPF_REG_6,
                       (int16_t)offsetof(struct __sk_buff, protocol)));
  if (has4 && has6) {
    j_v4 = emit(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_1, htons(ETH_P_IP), 0));
    j_v6 = emit(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_1, htons(ETH_P_IPV6), 0));
    jump_out(&b, BPF_JMP_A(0));
  } else if (has4) {
    jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, htons(ETH_P_IP), 0));
  } else {
    jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, htons(ETH_P_IPV6), 0));
  }

  if (has4) {
    if (has6)
      patch(&b, j_v4, b.n);
    emit_load_hdr(&b, l2_off, 20);

    /* Version 4 and IHL >= 5. */
    emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 0));
    emit(&b, BPF_MOV64_REG(BPF_REG_2, BPF_REG_1));
    emit(&b, BPF_ALU32_IMM(BPF_AND, BPF_REG_2, 0xf0));
    jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_2, 0x40, 0));
    emit(&b, BPF_ALU32_IMM(BPF_AND, BPF_REG_1, 0x0f));
    jump_out(&b, BPF_JMP_IMM(BPF_JLT, BPF_REG_1, 5, 0));

    /* Keep ttl <= 1 (traceroute / loop guard) and skip if already 65. */
    emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 8));
    jump_out(&b, BPF_JMP_IMM(BPF_JLE, BPF_REG_1, 1, 0));
    jump_out(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_1, TTL_INGRESS, 0));

    /* saddr in src4 (32-bit XOR + compare to 0 avoids 64-bit sign extension
     * of imm when bit 31 is set, without requiring Linux 5.1+ BPF_JMP32). */
    emit(&b, BPF_LDX_MEM(BPF_W, BPF_REG_1, BPF_REG_10, HDR_OFF + 12));
    if (mask4 != 0xffffffffu)
      emit(&b, BPF_ALU32_IMM(BPF_AND, BPF_REG_1, (int32_t)mask4));
    emit(&b, BPF_ALU32_IMM(BPF_XOR, BPF_REG_1, (int32_t)net4));
    jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 0, 0));

    /* Skip traffic destined to the local subnet (gateway / other clients). */
    emit(&b, BPF_LDX_MEM(BPF_W, BPF_REG_1, BPF_REG_10, HDR_OFF + 16));
    if (mask4 != 0xffffffffu)
      emit(&b, BPF_ALU32_IMM(BPF_AND, BPF_REG_1, (int32_t)mask4));
    emit(&b, BPF_ALU32_IMM(BPF_XOR, BPF_REG_1, (int32_t)net4));
    jump_out(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_1, 0, 0));

    /* Skip IPv4 link-local, multicast and broadcast destinations. */
    emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 16));
    size_t j_not_ll4 = emit(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 169, 0));
    emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_2, BPF_REG_10, HDR_OFF + 17));
    jump_out(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_2, 254, 0));
    patch(&b, j_not_ll4, b.n);
    emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 16));
    jump_out(&b, BPF_JMP_IMM(BPF_JGE, BPF_REG_1, 224, 0));

    emit_set_ttl4(&b, l2_off, TTL_INGRESS);
    if (has6)
      jump_out(&b, BPF_JMP_A(0));
  }

  if (has6) {
    if (has4)
      patch(&b, j_v6, b.n);
    emit_load_hdr(&b, l2_off, 40);

    /* Version 6. */
    emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 0));
    emit(&b, BPF_ALU32_IMM(BPF_AND, BPF_REG_1, 0xf0));
    jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 0x60, 0));

    /* Keep hop_limit <= 1 and skip if already 65. */
    emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 7));
    jump_out(&b, BPF_JMP_IMM(BPF_JLE, BPF_REG_1, 1, 0));
    jump_out(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_1, TTL_INGRESS, 0));

    /* RFC 4861: ICMPv6 NDP (types 133..137) mandates hop_limit == 255; leave
     * those untouched, while forwarded ICMPv6 traffic (e.g. echo with 255)
     * still gets normalized to 65. */
    size_t j_not_255 = emit(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 255, 0));
    emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_2, BPF_REG_10, HDR_OFF + 6));
    size_t j_not_icmp6 = emit(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_2, 58, 0));
    emit(&b, BPF_MOV64_REG(BPF_REG_1, BPF_REG_6));
    emit(&b, BPF_MOV64_IMM(BPF_REG_2, l2_off + 40));
    emit(&b, BPF_MOV64_REG(BPF_REG_3, BPF_REG_10));
    emit(&b, BPF_ALU64_IMM(BPF_ADD, BPF_REG_3, ICMP_TYPE_OFF));
    emit(&b, BPF_MOV64_IMM(BPF_REG_4, 1));
    emit(&b, BPF_EMIT_CALL(BPF_FUNC_skb_load_bytes));
    jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_0, 0, 0));
    emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, ICMP_TYPE_OFF));
    emit(&b, BPF_ALU32_IMM(BPF_SUB, BPF_REG_1, 133));
    jump_out(&b, BPF_JMP_IMM(BPF_JLE, BPF_REG_1, 4, 0));
    patch(&b, j_not_255, b.n);
    patch(&b, j_not_icmp6, b.n);

    /* Skip multicast (ff00::/8) and link-local (fe80::/10) destinations. */
    emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 24));
    jump_out(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_1, 0xff, 0));
    size_t j_not_ll = emit(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 0xfe, 0));
    emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_2, BPF_REG_10, HDR_OFF + 25));
    emit(&b, BPF_ALU32_IMM(BPF_AND, BPF_REG_2, 0xc0));
    jump_out(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_2, 0x80, 0));
    patch(&b, j_not_ll, b.n);

    if (has_local6) {
      /* Do not alter packets addressed to the phone's own IPv6 gateway. */
      size_t local_miss[4];
      for (int i = 0; i < 4; i++) {
        emit(&b,
             BPF_LDX_MEM(BPF_W, BPF_REG_1, BPF_REG_10, HDR_OFF + 24 + i * 4));
        emit(&b, BPF_ALU32_IMM(BPF_XOR, BPF_REG_1, (int32_t)local6_words[i]));
        local_miss[i] = emit(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 0, 0));
      }
      jump_out(&b, BPF_JMP_A(0));
      size_t local_continue = b.n;
      for (int i = 0; i < 4; i++)
        patch(&b, local_miss[i], local_continue);
    }

    /* saddr in src6. Unlike IPv4, daddr in src6 is not skipped: in shared /64
     * mode clients use off-link forwarding to reach peers on the upstream /64,
     * and local NDP is already exempted above. */
    for (int i = 0; i < 4; i++) {
      if (!mask6[i])
        continue;
      emit(&b, BPF_LDX_MEM(BPF_W, BPF_REG_1, BPF_REG_10,
                           (int16_t)(HDR_OFF + 8 + i * 4)));
      if (mask6[i] != 0xffffffffu)
        emit(&b, BPF_ALU32_IMM(BPF_AND, BPF_REG_1, (int32_t)mask6[i]));
      emit(&b, BPF_ALU32_IMM(BPF_XOR, BPF_REG_1, (int32_t)net6[i]));
      jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 0, 0));
    }

    emit_set_hl6(&b, l2_off, TTL_INGRESS);
  }
  return finish(&b, out, max_insns);
}

/* Some upstreams send everything with TTL 1, which stops sharing: the phone
 * takes its own packets, but ip_forward drops a forwarded reply with TTL 1
 * before any FORWARD rule sees it. This one goes on the upstream's ingress,
 * which runs before ip_forward, and raises TTL or hop limit 1 to 64; 0 has
 * already run out. Only unicast: IGMP and MLD send TTL 1 to multicast on
 * purpose, and a broadcast or link-local packet is never forwarded. In routed
 * mode the clients' IPv4 replies still carry the phone's address here, before
 * conntrack undoes the NAT, so the phone's own packets are raised too, which
 * does them no harm. Nor is the destination checked otherwise: a packet a
 * broken upstream routed through the phone and back would get 64 again each
 * time it came in at 1, and only following every address the phone takes
 * (DHCP, rotating IPv6 privacy addresses) would rule that out. Returns the
 * count, or -1. */
int ttl_bpf_build_up(int l2_off, struct bpf_insn *out, size_t max_insns) {
  if (l2_off < 0 || l2_off > 64)
    return -1;
  struct bpf_prog_buf b = {.n = 0, .nouts = 0};
  emit(&b, BPF_MOV64_REG(BPF_REG_6, BPF_REG_1));
  emit(&b, BPF_LDX_MEM(BPF_W, BPF_REG_1, BPF_REG_6,
                       (int16_t)offsetof(struct __sk_buff, protocol)));
  size_t j_v6 = emit(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_1, htons(ETH_P_IPV6), 0));
  jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, htons(ETH_P_IP), 0));

  emit_load_hdr(&b, l2_off, 20);
  emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 0));
  emit(&b, BPF_ALU32_IMM(BPF_AND, BPF_REG_1, 0xf0));
  jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 0x40, 0));
  emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 8));
  jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 1, 0));
  /* Multicast and broadcast from 224 up, then 169.254/16. */
  emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 16));
  jump_out(&b, BPF_JMP_IMM(BPF_JGE, BPF_REG_1, 224, 0));
  size_t j_not_ll4 = emit(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 169, 0));
  emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_2, BPF_REG_10, HDR_OFF + 17));
  jump_out(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_2, 254, 0));
  patch(&b, j_not_ll4, b.n);
  emit_set_ttl4(&b, l2_off, TTL_UP);
  jump_out(&b, BPF_JMP_A(0));

  patch(&b, j_v6, b.n);
  emit_load_hdr(&b, l2_off, 40);
  emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 0));
  emit(&b, BPF_ALU32_IMM(BPF_AND, BPF_REG_1, 0xf0));
  jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 0x60, 0));
  emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 7));
  jump_out(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 1, 0));
  /* ff00::/8, then fe80::/10. */
  emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_1, BPF_REG_10, HDR_OFF + 24));
  jump_out(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_1, 0xff, 0));
  size_t j_not_ll6 = emit(&b, BPF_JMP_IMM(BPF_JNE, BPF_REG_1, 0xfe, 0));
  emit(&b, BPF_LDX_MEM(BPF_B, BPF_REG_2, BPF_REG_10, HDR_OFF + 25));
  emit(&b, BPF_ALU32_IMM(BPF_AND, BPF_REG_2, 0xc0));
  jump_out(&b, BPF_JMP_IMM(BPF_JEQ, BPF_REG_2, 0x80, 0));
  patch(&b, j_not_ll6, b.n);
  emit_set_hl6(&b, l2_off, TTL_UP);
  return finish(&b, out, max_insns);
}

static int bpf_load_sched_cls(const struct bpf_insn *insns, size_t count) {
#ifdef __NR_bpf
  union bpf_attr attr;
  memset(&attr, 0, sizeof(attr));
  attr.prog_type = BPF_PROG_TYPE_SCHED_CLS;
  attr.insn_cnt = (uint32_t)count;
  attr.insns = (uint64_t)(uintptr_t)insns;
  attr.license = (uint64_t)(uintptr_t) "GPL";
  int fd = (int)syscall(__NR_bpf, BPF_PROG_LOAD, &attr, sizeof(attr));
  return fd < 0 ? -errno : fd;
#else
  (void)insns;
  (void)count;
  return -ENOSYS;
#endif
}

static int tc_clsact_op(struct nl *nl, int ifindex, bool add) {
  struct nl_req r;
  struct tcmsg *t =
      nl_req_init(&r, add ? RTM_NEWQDISC : RTM_DELQDISC,
                  add ? (NLM_F_CREATE | NLM_F_EXCL) : 0, sizeof(*t));
  t->tcm_family = AF_UNSPEC;
  t->tcm_ifindex = ifindex;
  t->tcm_handle = TC_H_MAKE(TC_H_CLSACT, 0);
  t->tcm_parent = TC_H_CLSACT;
  nl_attr_str(&r, TCA_KIND, "clsact");
  return nl_talk(nl, &r);
}

static int tc_bpf_attach(struct nl *nl, int ifindex, uint32_t handle,
                         int prog_fd, const char *name) {
  struct nl_req r;
  struct tcmsg *t =
      nl_req_init(&r, RTM_NEWTFILTER, NLM_F_CREATE | NLM_F_REPLACE, sizeof(*t));
  t->tcm_family = AF_UNSPEC;
  t->tcm_ifindex = ifindex;
  t->tcm_handle = handle;
  t->tcm_parent = VAP_TC_PARENT;
  t->tcm_info = TC_H_MAKE(VAP_TC_PRIO << 16, htons(ETH_P_ALL));
  nl_attr_str(&r, TCA_KIND, "bpf");
  struct rtattr *opts = nl_nest_begin(&r, TCA_OPTIONS);
  nl_attr_u32(&r, TCA_BPF_FD, (uint32_t)prog_fd);
  nl_attr_str(&r, TCA_BPF_NAME, name);
  nl_attr_u32(&r, TCA_BPF_FLAGS, TCA_BPF_FLAG_ACT_DIRECT);
  nl_nest_end(&r, opts);
  return nl_talk(nl, &r);
}

static int tc_bpf_detach(struct nl *nl, int ifindex, uint32_t handle) {
  struct nl_req r;
  struct tcmsg *t = nl_req_init(&r, RTM_DELTFILTER, 0, sizeof(*t));
  t->tcm_family = AF_UNSPEC;
  t->tcm_ifindex = ifindex;
  t->tcm_handle = handle;
  t->tcm_parent = VAP_TC_PARENT;
  t->tcm_info = TC_H_MAKE(VAP_TC_PRIO << 16, htons(ETH_P_ALL));
  nl_attr_str(&r, TCA_KIND, "bpf");
  int ret = nl_talk(nl, &r);
  return ret == -ENOENT || ret == -EINVAL || ret == -ENODEV ? 0 : ret;
}

static int iface_l2_off(int ifindex) {
  char name[IF_NAMESIZE];
  if (!if_indextoname((unsigned)ifindex, name))
    return -1;
  int fd = socket(AF_INET, SOCK_DGRAM | SOCK_CLOEXEC, 0);
  if (fd < 0)
    return -1;
  struct ifreq ifr;
  memset(&ifr, 0, sizeof(ifr));
  snprintf(ifr.ifr_name, sizeof(ifr.ifr_name), "%s", name);
  int ret = ioctl(fd, SIOCGIFHWADDR, &ifr);
  close(fd);
  if (ret < 0)
    return -1;
  if (ifr.ifr_hwaddr.sa_family == ARPHRD_ETHER ||
      ifr.ifr_hwaddr.sa_family == ARPHRD_LOOPBACK)
    return ETH_HLEN;
  return 0;
}

/* Load n insns and attach them under handle on one interface's ingress,
 * creating clsact when absent. */
static int attach_prog(struct nl *nl, int ifindex, const struct bpf_insn *insns,
                       int n, uint32_t handle, const char *name) {
  if (n <= 0)
    return -1;
  int prog = bpf_load_sched_cls(insns, (size_t)n);
  if (prog < 0)
    return -1;
  int qret = tc_clsact_op(nl, ifindex, true);
  int ret = -1;
  if (qret == 0 || qret == -EEXIST)
    ret = tc_bpf_attach(nl, ifindex, handle, prog, name);
  close(prog);
  return ret == 0 ? 0 : -1;
}

/* Attach our ingress filter to one interface. */
static int bpf_attach_one(struct nl *nl, int ifindex, const char *src4,
                          const char *src6, const char *local6) {
  int l2 = iface_l2_off(ifindex);
  if (l2 < 0)
    return -1;
  struct bpf_insn insns[128];
  int n = ttl_bpf_build(src4, src6, local6, l2, insns,
                        sizeof(insns) / sizeof(insns[0]));
  return attach_prog(nl, ifindex, insns, n, VAP_TC_HANDLE, "vap_ttl");
}

/* Managed mode gives no interface name: find the host interface(s) carrying
 * an address in src4 (Droidspaces' bridge / veth). */
static int find_ifaces_for_net4(struct nl *nl, const char *src4, int *out,
                                int max) {
  uint32_t net4, mask4;
  if (parse_prefix_u32(AF_INET, src4, &net4, &mask4) < 0)
    return 0;
  struct addr_info addrs[64];
  int n = addr_list(nl, AF_INET, 0, addrs, 64);
  int found = 0;
  for (int i = 0; i < n && found < max; i++) {
    char name[IF_NAMESIZE];
    if (!if_indextoname((unsigned)addrs[i].ifindex, name) ||
        strncmp(name, "ds-", 3))
      continue;
    uint32_t ip;
    if (inet_pton(AF_INET, addrs[i].addr, &ip) != 1)
      continue;
    if ((ip & mask4) != net4)
      continue;
    bool dup = false;
    for (int j = 0; j < found; j++)
      if (out[j] == addrs[i].ifindex)
        dup = true;
    if (!dup)
      out[found++] = addrs[i].ifindex;
  }
  return found;
}

static int bpf_ifaces[16];
static int bpf_nifaces;
/* Where the upstream filter went, by index; see ttl_upstream. */
static int up_ifs[2], up_n;
static bool up_ok[2];

/* Our filter under handle off every link, by its handle alone, so a stop
 * finds it without knowing where the start put it. */
static void bpf_clear(uint32_t handle) {
  struct nl nl;
  if (nl_open(&nl) < 0)
    return;
  struct if_nameindex *all = if_nameindex();
  if (all) {
    for (struct if_nameindex *i = all; i->if_index; i++)
      tc_bpf_detach(&nl, (int)i->if_index, handle);
    if_freenameindex(all);
  }
  nl_close(&nl);
  if (handle == VAP_TC_HANDLE)
    bpf_nifaces = 0;
  else
    up_n = up_ifs[0] = up_ifs[1] = up_ok[0] = up_ok[1] = 0;
}

static bool iface_in(const int *ifaces, int n, int ifindex) {
  for (int i = 0; i < n; i++)
    if (ifaces[i] == ifindex)
      return true;
  return false;
}

bool ttl_bpf_attached(const char *iface) {
  unsigned index = iface && *iface ? if_nametoindex(iface) : 0;
  return index && iface_in(bpf_ifaces, bpf_nifaces, (int)index);
}

static int bpf_apply(const char *iface, const char *src4, const char *src6,
                     const char *local6) {
  struct nl nl;
  if (nl_open(&nl) < 0)
    return -1;
  int ifaces[16], n = 0;
  if (iface && *iface) {
    unsigned idx = if_nametoindex(iface);
    if (idx)
      ifaces[n++] = (int)idx;
  } else if (src4 && *src4) {
    n = find_ifaces_for_net4(&nl, src4, ifaces, 16);
  }
  int applied[16], ok = 0;
  for (int i = 0; i < n; i++) {
    if (bpf_attach_one(&nl, ifaces[i], src4, src6, local6) == 0)
      applied[ok++] = ifaces[i];
  }
  if (n > 0 && ok == n) {
    for (int i = 0; i < bpf_nifaces; i++)
      if (!iface_in(applied, ok, bpf_ifaces[i]))
        tc_bpf_detach(&nl, bpf_ifaces[i], VAP_TC_HANDLE);
    memcpy(bpf_ifaces, applied, (size_t)ok * sizeof(applied[0]));
    bpf_nifaces = ok;
    nl_close(&nl);
    return 0;
  }
  for (int i = 0; i < ok; i++)
    if (!iface_in(bpf_ifaces, bpf_nifaces, applied[i]))
      tc_bpf_detach(&nl, applied[i], VAP_TC_HANDLE);
  nl_close(&nl);
  return -1;
}

bool ttl_bpf_supported(void) {
  /* First verify the real IPv4+IPv6 bytecode passes this kernel's verifier
   * (covers CONFIG_BPF_SYSCALL, SELinux, and bpf_l3_csum_replace). */
  struct bpf_insn insns[128];
  int n = ttl_bpf_build("192.168.42.0/24", "fd76:6170:42::/64", NULL, ETH_HLEN,
                        insns, sizeof(insns) / sizeof(insns[0]));
  if (n <= 0)
    return false;
  int real = bpf_load_sched_cls(insns, (size_t)n);
  if (real < 0)
    return false;
  close(real);

  /* Then verify clsact + cls_bpf direct-action attach using a no-op program
   * on lo, removing clsact afterwards only if this probe created it. */
  unsigned lo = if_nametoindex("lo");
  if (!lo)
    return false;
  const struct bpf_insn noop[2] = {
      BPF_MOV64_IMM(BPF_REG_0, TC_ACT_UNSPEC),
      BPF_EXIT_INSN(),
  };
  int prog = bpf_load_sched_cls(noop, 2);
  if (prog < 0)
    return false;
  struct nl nl;
  if (nl_open(&nl) < 0) {
    close(prog);
    return false;
  }
  int qret = tc_clsact_op(&nl, (int)lo, true);
  bool ok = false;
  if (qret == 0 || qret == -EEXIST) {
    ok = tc_bpf_attach(&nl, (int)lo, VAP_TC_PROBE_HANDLE, prog,
                       "vap_ttl_probe") == 0;
    tc_bpf_detach(&nl, (int)lo, VAP_TC_PROBE_HANDLE);
    if (qret == 0)
      tc_clsact_op(&nl, (int)lo, false);
  }
  nl_close(&nl);
  close(prog);
  return ok;
}

/* Which one is on, for the refresh. The monitor inherits it after fork, but a
 * stop is a new process that never knew it, so ttl_clear clears both. */
static int ttl_mode;

bool ttl_supported(void) { return ttl_bpf_supported() || ipt_ttl_supported(); }

void ttl_clear(void) {
  bpf_clear(VAP_TC_UP_HANDLE);
  bpf_clear(VAP_TC_HANDLE);
  ipt_ttl_clear();
  ttl_mode = 0;
}

int ttl_apply(const char *iface, const char *src4, const char *src6,
              const char *local6) {
  /* Not the upstream filter: a refresh that starts over lands here, and
   * ttl_upstream is what moves that one. */
  bpf_clear(VAP_TC_HANDLE);
  ipt_ttl_clear();
  ttl_mode = 0;
  if (bpf_apply(iface, src4, src6, local6) == 0) {
    ttl_mode = TTL_BPF;
    return TTL_BPF;
  }
  if (ipt_ttl_apply(src4, src6) == 0) {
    ttl_mode = TTL_IPT;
    return TTL_IPT;
  }
  return -1;
}

int ttl_refresh(const char *iface, const char *src4, const char *src6,
                const char *local6) {
  if (ttl_mode == TTL_BPF) {
    if (bpf_apply(iface, src4, src6, local6) == 0)
      return TTL_BPF;
    /* A failed replacement leaves the old filter working, so keep it. Start
     * over, iptables included, only when its link is gone (a container
     * restart makes a new one, with a new index) and took the filter along. */
    char name[IF_NAMESIZE];
    for (int i = 0; i < bpf_nifaces; i++)
      if (if_indextoname((unsigned)bpf_ifaces[i], name))
        return -1;
  }
  if (ttl_mode == TTL_IPT)
    return ipt_ttl_refresh(src4, src6) == 0 ? TTL_IPT : -1;
  return ttl_apply(iface, src4, src6, local6);
}

static void up_filter_cb(const struct nlmsghdr *h, void *arg) {
  if (h->nlmsg_type == RTM_NEWTFILTER &&
      ((const struct tcmsg *)NLMSG_DATA(h))->tcm_handle == VAP_TC_UP_HANDLE)
    *(bool *)arg = true;
}

/* Is the upstream filter on ifindex's ingress, in the kernel's own list? */
static bool up_present(int ifindex) {
  struct nl nl;
  if (nl_open(&nl) < 0)
    return true; /* cannot tell: leave it be rather than churn */
  struct nl_req r;
  struct tcmsg *t = nl_req_init(&r, RTM_GETTFILTER, 0, sizeof(*t));
  t->tcm_family = AF_UNSPEC;
  t->tcm_ifindex = ifindex;
  t->tcm_parent = VAP_TC_PARENT;
  /* A link with no clsact left dumps nothing, which reads as gone. */
  bool on = false;
  nl_dump(&nl, &r, up_filter_cb, &on);
  nl_close(&nl);
  return on;
}

bool ttl_up_attached(const char *iface) {
  unsigned idx = if_nametoindex(iface);
  return idx && up_present((int)idx);
}

int ttl_upstream(const struct upstream *up) {
  int want[2] = {0, 0}, n = 0;
  /* eBPF or nothing: no iptables rule runs before ip_forward's check. */
  if (ttl_mode == TTL_BPF && up && up->table) {
    /* Behind CLAT the IPv4 replies come out of v4-<iface> and the IPv6 ones
     * arrive on <iface> itself. */
    want[n++] = (int)if_nametoindex(up->iface);
    if (strcmp(upstream_v6_iface(up), up->iface))
      want[n++] = (int)if_nametoindex(upstream_v6_iface(up));
  }
  /* The monitor asks every beat: a link that came back under the same name
   * has a new index, and its filter went with the old one. On the same links
   * it only puts back a filter something else took off (a tc cleanup, a
   * flushed clsact); one the link refused is not asked again. */
  if (n == up_n && !memcmp(want, up_ifs, sizeof(want))) {
    bool gone = false;
    for (int i = 0; i < n; i++)
      gone |= up_ok[i] && !up_present(want[i]);
    if (!gone)
      return 0;
  }
  bpf_clear(VAP_TC_UP_HANDLE);
  /* Kept even when one is refused, so a refusal is warned once, not every
   * beat; a new index tries again. */
  memcpy(up_ifs, want, sizeof(want));
  up_n = n;
  struct nl nl;
  if (n && nl_open(&nl) < 0)
    return -1;
  int ret = 0;
  for (int i = 0; i < n; i++) {
    int l2 = want[i] ? iface_l2_off(want[i]) : -1;
    struct bpf_insn insns[128];
    int len =
        l2 < 0 ? -1
               : ttl_bpf_build_up(l2, insns, sizeof(insns) / sizeof(insns[0]));
    up_ok[i] = attach_prog(&nl, want[i], insns, len, VAP_TC_UP_HANDLE,
                           "vap_ttl_up") == 0;
    if (!up_ok[i]) {
      vap_warn("TTL fix: replies arriving on %s with TTL 1 are not let "
               "through.",
               i ? upstream_v6_iface(up) : up->iface);
      ret = -1;
    }
  }
  if (n)
    nl_close(&nl);
  return ret;
}
