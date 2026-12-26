/* The netlink layer against a real kernel, in a throwaway user and network
 * namespace, so it needs neither root nor a phone.
 * Copyright (c) 2026 ravindu644
 * SPDX-License-Identifier: GPL-3.0-or-later */
#include <errno.h>
#include <fcntl.h>
#include <linux/bpf.h>
#include <linux/if_ether.h>
#include <linux/pkt_cls.h>
#include <net/if.h>
#include <sched.h>
#include <stdbool.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/socket.h>
#include <sys/syscall.h>
#include <sys/wait.h>
#include <unistd.h>

#include "../src/mode/internal.h"
#include "../src/net/internal.h"
#include "check.h"
#include "cmd/cmd.h"
#include "core/core.h"
#include "mode/mode.h"
#include "net/ipt/ipt.h"
#include "net/net.h"

static int ifreq_get(const char *name, unsigned long req, struct ifreq *ifr) {
  int s = socket(AF_INET, SOCK_DGRAM | SOCK_CLOEXEC, 0);
  memset(ifr, 0, sizeof(*ifr));
  snprintf(ifr->ifr_name, IFNAMSIZ, "%s", name);
  int ret = ioctl(s, req, ifr);
  close(s);
  return ret;
}

/* IFF_RUNNING follows the carrier through the kernel's linkwatch work, a moment
 * after the link changed. */
static bool wait_running(const char *name, bool want) {
  struct ifreq ifr;
  for (int i = 0; i < 200; i++) {
    if (ifreq_get(name, SIOCGIFFLAGS, &ifr) == 0 &&
        !!(ifr.ifr_flags & IFF_RUNNING) == want)
      return true;
    usleep(10000);
  }
  return false;
}

/* cmd_interfaces' stdout. Its lines fit a pipe's buffer. */
static int interfaces_output(char *out, size_t size) {
  int p[2], saved = dup(STDOUT_FILENO);
  if (saved < 0 || pipe(p) < 0)
    return -1;
  fflush(stdout);
  dup2(p[1], STDOUT_FILENO);
  int ret = cmd_interfaces(NULL);
  fflush(stdout);
  dup2(saved, STDOUT_FILENO);
  close(saved);
  close(p[1]);
  ssize_t n = read(p[0], out, size - 1);
  close(p[0]);
  out[n > 0 ? n : 0] = '\0';
  return ret;
}

/* Root already (a phone): a network namespace is all it takes, and uids
 * outside 0 stay valid, which the Android 15 netd rule needs. */
static bool real_root;

static int map_root(void) {
  char buf[64];
  real_root = geteuid() == 0;
  if (real_root)
    return unshare(CLONE_NEWNET);
  uid_t uid = getuid();
  gid_t gid = getgid();
  if (unshare(CLONE_NEWUSER | CLONE_NEWNET) < 0)
    return -1;
  int fd = open("/proc/self/setgroups", O_WRONLY);
  if (fd >= 0) {
    if (write(fd, "deny", 4) < 0)
      return -1;
    close(fd);
  }
  snprintf(buf, sizeof(buf), "0 %d 1", (int)uid);
  fd = open("/proc/self/uid_map", O_WRONLY);
  if (fd < 0 || write(fd, buf, strlen(buf)) < 0)
    return -1;
  close(fd);
  snprintf(buf, sizeof(buf), "0 %d 1", (int)gid);
  fd = open("/proc/self/gid_map", O_WRONLY);
  if (fd < 0 || write(fd, buf, strlen(buf)) < 0)
    return -1;
  close(fd);
  return 0;
}

/* iproute2's ip, for the netd rules the engine itself never writes; NULL
 * when the host has none, and those checks are skipped. */
static const char *ip_bin(void) {
  static const char *const paths[] = {"/usr/sbin/ip", "/usr/bin/ip", "/sbin/ip",
                                      "/system/bin/ip"};
  for (size_t i = 0; i < sizeof(paths) / sizeof(paths[0]); i++)
    if (access(paths[i], X_OK) == 0)
      return paths[i];
  return NULL;
}

static int ip(const char *a, const char *b, const char *c, const char *d,
              const char *e, const char *f, const char *g, const char *h) {
  const char *argv[] = {ip_bin(), a, b, c, d, e, f, g, h, NULL};
  return run_quiet(argv);
}

static uint16_t ip4_csum(const uint8_t *hdr, size_t len) {
  uint32_t sum = 0;
  for (size_t i = 0; i + 1 < len; i += 2)
    sum += (uint32_t)((hdr[i] << 8) | hdr[i + 1]);
  while (sum >> 16)
    sum = (sum & 0xffffu) + (sum >> 16);
  return (uint16_t)~sum;
}

static int bpf_test_run(int prog_fd, uint8_t *pkt, size_t len) {
#ifdef __NR_bpf
  uint8_t out[128];
  union bpf_attr attr;
  memset(&attr, 0, sizeof(attr));
  attr.test.prog_fd = (uint32_t)prog_fd;
  attr.test.data_in = (uint64_t)(uintptr_t)pkt;
  attr.test.data_size_in = (uint32_t)len;
  attr.test.data_out = (uint64_t)(uintptr_t)out;
  attr.test.data_size_out = sizeof(out);
  attr.test.repeat = 1;
  if (syscall(__NR_bpf, BPF_PROG_TEST_RUN, &attr, sizeof(attr)) < 0)
    return -errno;
  if (attr.test.retval != (uint32_t)TC_ACT_UNSPEC ||
      attr.test.data_size_out != len)
    return -EIO;
  memcpy(pkt, out, len);
  return 0;
#else
  (void)prog_fd;
  (void)pkt;
  (void)len;
  return -ENOSYS;
#endif
}

static int bpf_load_insns(const struct bpf_insn *insns, int n) {
#ifdef __NR_bpf
  if (n <= 0)
    return -1;
  union bpf_attr attr;
  memset(&attr, 0, sizeof(attr));
  attr.prog_type = BPF_PROG_TYPE_SCHED_CLS;
  attr.insn_cnt = (uint32_t)n;
  attr.insns = (uint64_t)(uintptr_t)insns;
  attr.license = (uint64_t)(uintptr_t) "GPL";
  return (int)syscall(__NR_bpf, BPF_PROG_LOAD, &attr, sizeof(attr));
#else
  (void)insns;
  return -1;
#endif
}

static int bpf_load_test(const char *src4, const char *src6,
                         const char *local6) {
  struct bpf_insn insns[128];
  return bpf_load_insns(
      insns, ttl_bpf_build(src4, src6, local6, ETH_HLEN, insns, 128));
}

static bool bpf_can_load_sched_cls(void) {
#ifdef __NR_bpf
  const struct bpf_insn noop[2] = {
      {.code = BPF_ALU64 | BPF_MOV | BPF_K,
       .dst_reg = BPF_REG_0,
       .imm = TC_ACT_UNSPEC},
      {.code = BPF_JMP | BPF_EXIT},
  };
  union bpf_attr attr;
  memset(&attr, 0, sizeof(attr));
  attr.prog_type = BPF_PROG_TYPE_SCHED_CLS;
  attr.insn_cnt = 2;
  attr.insns = (uint64_t)(uintptr_t)noop;
  attr.license = (uint64_t)(uintptr_t) "GPL";
  int fd = (int)syscall(__NR_bpf, BPF_PROG_LOAD, &attr, sizeof(attr));
  if (fd < 0)
    return false;
  close(fd);
  return true;
#else
  return false;
#endif
}

static void make_eth_ip4(uint8_t pkt[34], uint8_t ttl, const char *src,
                         const char *dst) {
  memset(pkt, 0, 34);
  pkt[12] = 0x08;
  pkt[13] = 0x00;
  pkt[14] = 0x45;
  pkt[17] = 20;
  pkt[22] = ttl;
  pkt[23] = 17; /* UDP */
  CHECK(inet_pton(AF_INET, src, pkt + 26) == 1);
  CHECK(inet_pton(AF_INET, dst, pkt + 30) == 1);
  uint16_t c = ip4_csum(pkt + 14, 20);
  pkt[24] = (uint8_t)(c >> 8);
  pkt[25] = (uint8_t)(c & 0xff);
}

static void make_eth_ip6(uint8_t pkt[58], uint8_t hl, uint8_t nh,
                         uint8_t icmp_type, const char *src, const char *dst) {
  memset(pkt, 0, 58);
  pkt[12] = 0x86;
  pkt[13] = 0xdd;
  pkt[14] = 0x60;
  pkt[19] = 4; /* payload length */
  pkt[20] = nh;
  pkt[21] = hl;
  CHECK(inet_pton(AF_INET6, src, pkt + 22) == 1);
  CHECK(inet_pton(AF_INET6, dst, pkt + 38) == 1);
  pkt[54] = icmp_type;
}

static void test_ttl_bpf(void) {
  struct bpf_insn insns[128];
  CHECK(ttl_bpf_build("192.168.42.0/24", NULL, NULL, ETH_HLEN, insns, 128) > 0);
  CHECK(ttl_bpf_build("192.168.42.0/24", "fd76:6170:42::/64", NULL, ETH_HLEN,
                      insns, 128) > 0);
  CHECK(ttl_bpf_build("172.28.0.0/16", "fd64:7370::/48", NULL, ETH_HLEN, insns,
                      128) > 0);
  CHECK(ttl_bpf_build(NULL, NULL, NULL, ETH_HLEN, insns, 128) < 0);
  CHECK(ttl_bpf_build("not-a-cidr", NULL, NULL, ETH_HLEN, insns, 128) < 0);
  CHECK(ttl_bpf_build("192.168.42.0/24", NULL, NULL, ETH_HLEN, insns, 4) < 0);

  /* Probe with an independent trivial program so a verifier regression in
   * ttl_bpf_build() fails the test instead of silently skipping it. */
  if (!bpf_can_load_sched_cls()) {
    fprintf(stderr, "check: BPF_PROG_LOAD(SCHED_CLS) unavailable here, live "
                    "TTL BPF skipped\n");
    return;
  }

  /* Run the real bytecode through the kernel verifier and BPF_PROG_TEST_RUN. */
  int fd = bpf_load_test("192.168.42.0/24", "fd76:6170:42::/64", NULL);
  CHECK(fd >= 0);
  if (fd >= 0) {
    uint8_t p4[34];
    /* Forwarded IPv4 client packet -> TTL 65 with a valid header checksum. */
    make_eth_ip4(p4, 128, "192.168.42.10", "1.1.1.1");
    int run = bpf_test_run(fd, p4, sizeof(p4));
    if (run == -EINVAL || run == -ENOSYS) {
      fprintf(stderr,
              "check: no BPF_PROG_TEST_RUN here, packet checks skipped\n");
      close(fd);
      goto live_tc;
    }
    CHECK(run == 0);
    CHECK(p4[22] == 65 && ip4_csum(p4 + 14, 20) == 0);
    /* Traceroute (TTL 1), LAN destination, multicast, broadcast, wrong src. */
    make_eth_ip4(p4, 1, "192.168.42.10", "1.1.1.1");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 1);
    make_eth_ip4(p4, 64, "192.168.42.10", "192.168.42.1");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 64);
    make_eth_ip4(p4, 255, "192.168.42.10", "224.0.0.251");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 255);
    make_eth_ip4(p4, 64, "192.168.42.10", "255.255.255.255");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 64);
    make_eth_ip4(p4, 64, "192.168.42.10", "169.254.1.1");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 64);
    make_eth_ip4(p4, 64, "10.0.0.5", "1.1.1.1");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 64);

    /* Non-IP Ethernet frame (ARP) passes untouched. */
    uint8_t arp[42];
    memset(arp, 0, sizeof(arp));
    arp[12] = 0x08;
    arp[13] = 0x06;
    arp[22] = 0x55;
    CHECK(bpf_test_run(fd, arp, sizeof(arp)) == 0 && arp[22] == 0x55);

    /* Forwarded IPv6 -> hop limit 65; NDP types 133..137 with hl=255 stay 255,
     * while non-NDP ICMPv6 (e.g. Echo Request type 128 or type 138) with hl=255
     * is normalized to 65; multicast, link-local, hl=1 and wrong prefix stay
     * untouched. */
    uint8_t p6[58];
    make_eth_ip6(p6, 128, 17, 0, "fd76:6170:42::10", "2606:4700:4700::1111");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 65);
    make_eth_ip6(p6, 255, 58, 133, "fd76:6170:42::10", "fd76:6170:42::1");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 255);
    make_eth_ip6(p6, 255, 58, 135, "fd76:6170:42::10", "fd76:6170:42::1");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 255);
    make_eth_ip6(p6, 255, 58, 137, "fd76:6170:42::10", "fd76:6170:42::1");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 255);
    make_eth_ip6(p6, 255, 58, 128, "fd76:6170:42::10", "2606:4700:4700::1111");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 65);
    make_eth_ip6(p6, 255, 58, 138, "fd76:6170:42::10", "2606:4700:4700::1111");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 65);
    make_eth_ip6(p6, 64, 17, 0, "fd76:6170:42::10", "ff02::1");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 64);
    make_eth_ip6(p6, 64, 17, 0, "fd76:6170:42::10", "fe80::1");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 64);
    make_eth_ip6(p6, 1, 17, 0, "fd76:6170:42::10", "2606:4700:4700::1111");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 1);
    make_eth_ip6(p6, 64, 17, 0, "2001:db8::10", "2606:4700:4700::1111");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 64);
    close(fd);
  }

  fd = bpf_load_test("192.168.42.0/24", "fd76:6170:42::/64", "fd76:6170:42::1");
  CHECK(fd >= 0);
  if (fd >= 0) {
    uint8_t p6[58];
    make_eth_ip6(p6, 128, 17, 0, "fd76:6170:42::10", "fd76:6170:42::1");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 128);
    close(fd);
  }

  /* Bit-31-set IPv4 subnet (192.168.42.128/25 -> 0x802aa8c0 on LE) must match
   * without sign-extension mismatch in 64-bit JMP. */
  fd = bpf_load_test("192.168.42.128/25", NULL, NULL);
  CHECK(fd >= 0);
  if (fd >= 0) {
    uint8_t p4[34];
    make_eth_ip4(p4, 64, "192.168.42.130", "8.8.8.8");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 65 &&
          ip4_csum(p4 + 14, 20) == 0);
    close(fd);
  }

  /* The upstream filter: unicast with TTL 1 leaves with 64 and a good
   * checksum; TTL 0 and 2, IGMP, link-local, MLD and NDP are left alone. */
  struct bpf_insn up[128];
  fd = bpf_load_insns(up, ttl_bpf_build_up(ETH_HLEN, up, 128));
  CHECK(fd >= 0);
  if (fd >= 0) {
    uint8_t p4[34], p6[58];
    make_eth_ip4(p4, 1, "1.1.1.1", "192.168.1.115");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 64 &&
          ip4_csum(p4 + 14, 20) == 0);
    make_eth_ip4(p4, 0, "1.1.1.1", "192.168.1.115");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 0);
    make_eth_ip4(p4, 2, "1.1.1.1", "192.168.1.115");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 2);
    make_eth_ip4(p4, 1, "192.168.1.1", "224.0.0.1");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 1);
    make_eth_ip4(p4, 1, "169.254.1.2", "169.254.1.1");
    CHECK(bpf_test_run(fd, p4, sizeof(p4)) == 0 && p4[22] == 1);
    make_eth_ip6(p6, 1, 6, 0, "2001:db8::1", "2001:db8:1::5");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 64);
    make_eth_ip6(p6, 1, 58, 143, "fe80::1", "ff02::16");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 1);
    make_eth_ip6(p6, 1, 6, 0, "fe80::1", "fe80::2");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 1);
    make_eth_ip6(p6, 255, 58, 135, "fe80::1", "2001:db8:1::5");
    CHECK(bpf_test_run(fd, p6, sizeof(p6)) == 0 && p6[21] == 255);
    close(fd);
  }

live_tc:
  /* Live TC attach, atomic replace (refresh), managed-mode subnet lookup
   * (iface=NULL), and clean detach on vt-p. */
  if (!ttl_bpf_supported()) {
    fprintf(stderr, "check: clsact/cls_bpf unavailable here, live TC attach "
                    "skipped\n");
    return;
  }
  struct nl extra;
  CHECK(nl_open(&extra) == 0);
  /* Not wlan-test: MediaTek's gen4m driver takes any wlan or p2p link
   * that gets an IPv4 address for its own, in every namespace, and panics. */
  CHECK(link_add_veth(&extra, "ds-vtest", "vt-up", -1, NULL, 0) == 0);
  CHECK(addr_add(&extra, "ds-vtest", AF_INET, "192.168.42.2", 24, false) == 0);
  CHECK(addr_add(&extra, "vt-up", AF_INET, "192.168.42.3", 24, false) == 0);
  CHECK(link_set_up(&extra, "ds-vtest", true) == 0);
  CHECK(link_set_up(&extra, "vt-up", true) == 0);
  CHECK(ttl_apply(NULL, "192.168.42.0/24", NULL, NULL) == TTL_BPF);
  CHECK(ttl_bpf_attached("ds-vtest"));
  CHECK(!ttl_bpf_attached("vt-up"));
  /* A failed refresh keeps the filter while its link is there; once the link
   * is gone (a container restart), it starts over instead of saying BPF. */
  CHECK(ttl_refresh(NULL, "10.0.0.0/24", NULL, NULL) < 0);
  CHECK(ttl_bpf_attached("ds-vtest"));
  CHECK(link_del(&extra, "ds-vtest") == 0);
  CHECK(ttl_refresh(NULL, "10.0.0.0/24", NULL, NULL) != TTL_BPF);
  CHECK(ttl_apply("vt-p", "192.168.42.0/24", "fd76:6170:42::/64",
                  "fd76:6170:42::1") == TTL_BPF);
  CHECK(ttl_refresh("vt-p", "192.168.42.0/24", "fd76:6170:42::/64",
                    "fd76:6170:42::1") == TTL_BPF);
  /* The upstream filter goes on, stays on when nothing changed, follows its
   * link back under the same name, outlives a refresh that starts over, goes
   * on both CLAT links, and comes off with no upstream or ttl_clear. */
  struct upstream ups = {.table = 1032};
  snprintf(ups.iface, sizeof(ups.iface), "vt-u1");
  CHECK(link_add_veth(&extra, "vt-u1", "vt-u2", -1, NULL, 0) == 0);
  CHECK(ttl_upstream(&ups) == 0 && ttl_up_attached("vt-u1"));
  CHECK(ttl_upstream(&ups) == 0 && ttl_up_attached("vt-u1"));
  /* Someone else flushes clsact on the same link: the next beat puts it back. */
  struct nl_req del;
  struct tcmsg *q = nl_req_init(&del, RTM_DELQDISC, 0, sizeof(*q));
  q->tcm_family = AF_UNSPEC;
  q->tcm_ifindex = (int)if_nametoindex("vt-u1");
  q->tcm_handle = TC_H_MAKE(TC_H_CLSACT, 0);
  q->tcm_parent = TC_H_CLSACT;
  nl_attr_str(&del, TCA_KIND, "clsact");
  CHECK(nl_talk(&extra, &del) == 0 && !ttl_up_attached("vt-u1"));
  CHECK(ttl_upstream(&ups) == 0 && ttl_up_attached("vt-u1"));
  CHECK(link_del(&extra, "vt-u1") == 0);
  CHECK(link_add_veth(&extra, "vt-u1", "vt-u2", -1, NULL, 0) == 0);
  CHECK(ttl_upstream(&ups) == 0 && ttl_up_attached("vt-u1"));
  CHECK(ttl_apply("vt-p", "192.168.42.0/24", NULL, NULL) == TTL_BPF);
  CHECK(ttl_up_attached("vt-u1"));
  CHECK(link_add_veth(&extra, "v4-vtc", "vtc", -1, NULL, 0) == 0);
  snprintf(ups.iface, sizeof(ups.iface), "v4-vtc");
  CHECK(ttl_upstream(&ups) == 0 && ttl_up_attached("v4-vtc") &&
        ttl_up_attached("vtc") && !ttl_up_attached("vt-u1"));
  ups.table = 0;
  CHECK(ttl_upstream(&ups) == 0 && !ttl_up_attached("v4-vtc"));
  ups.table = 1032;
  CHECK(ttl_upstream(&ups) == 0 && ttl_up_attached("vtc"));
  ttl_clear();
  CHECK(!ttl_up_attached("v4-vtc") && !ttl_up_attached("vtc"));
  CHECK(link_del(&extra, "vt-u1") == 0);
  CHECK(link_del(&extra, "v4-vtc") == 0);
  nl_close(&extra);
}

static void test_netlink(void) {
  struct nl nl;
  CHECK(nl_open(&nl) == 0);
  CHECK(link_set_up(&nl, "lo", true) == 0);

  /* Links: a bridge, a veth at the managed-mode MTU, a MAC, a master. */
  static const uint8_t mac[6] = {0x02, 0x11, 0x22, 0x33, 0x44, 0x55};
  struct ifreq ifr;
  CHECK(link_add_bridge(&nl, "vt-br0") == 0);
  CHECK(link_add_veth(&nl, "vt-h", "vt-p", -1, mac, 1508) == 0);
  CHECK(ifreq_get("vt-h", SIOCGIFMTU, &ifr) == 0 && ifr.ifr_mtu == 1508);
  CHECK(ifreq_get("vt-p", SIOCGIFMTU, &ifr) == 0 && ifr.ifr_mtu == 1508);
  CHECK(ifreq_get("vt-p", SIOCGIFHWADDR, &ifr) == 0 &&
        !memcmp(ifr.ifr_hwaddr.sa_data, mac, 6));
  CHECK(link_set_master(&nl, "vt-h", "vt-br0") == 0);
  CHECK(link_set_up(&nl, "vt-h", true) == 0);
  CHECK(link_set_up(&nl, "vt-p", true) == 0);
  CHECK(ifreq_get("vt-h", SIOCGIFFLAGS, &ifr) == 0 && (ifr.ifr_flags & IFF_UP));
  CHECK(link_set_master(&nl, "vt-h", NULL) == 0);

  /* A veth whose far end is born in another namespace, named and with its
   * MAC: here is "the container", the namespace we step into is the host. */
  int here = open("/proc/self/ns/net", O_RDONLY | O_CLOEXEC);
  CHECK(unshare(CLONE_NEWNET) == 0);
  struct nl host;
  CHECK(nl_open(&host) == 0);
  CHECK(link_add_veth(&host, "vt-h2", "vt-lan", here, mac, 1508) == 0);
  CHECK(if_nametoindex("vt-h2") > 0 && if_nametoindex("vt-lan") == 0);
  nl_close(&host);
  CHECK(setns(here, CLONE_NEWNET) == 0);
  close(here);
  CHECK(if_nametoindex("vt-lan") > 0);
  CHECK(ifreq_get("vt-lan", SIOCGIFHWADDR, &ifr) == 0 &&
        !memcmp(ifr.ifr_hwaddr.sa_data, mac, 6));

  /* Addresses. */
  struct addr_info a[16];
  int idx = (int)if_nametoindex("vt-p");
  CHECK(addr_add(&nl, "vt-p", AF_INET, "192.168.42.1", 24, false) == 0);
  CHECK(addr_add(&nl, "vt-p", AF_INET6, "2001:db8:1:2::1", 64, true) == 0);
  int n = addr_list(&nl, AF_INET, idx, a, 16);
  CHECK(n == 1 && !strcmp(a[0].addr, "192.168.42.1") && a[0].prefix == 24);
  n = addr_list(&nl, AF_INET6, idx, a, 16);
  CHECK(n >= 1);
  int global = 0;
  for (int i = 0; i < n; i++)
    global += a[i].scope == RT_SCOPE_UNIVERSE;
  CHECK(global == 1);
  CHECK(addr_flush(&nl, "vt-p", AF_INET6, true) == 0);
  n = addr_list(&nl, AF_INET6, idx, a, 16);
  for (int i = 0; i < n; i++)
    CHECK(a[i].scope != RT_SCOPE_UNIVERSE);
  CHECK(addr_flush(&nl, "vt-p", AF_UNSPEC, false) == 0);
  CHECK(addr_list(&nl, AF_INET, idx, a, 16) == 0);

  /* Routes: the AP's connected route in main and in local_network (97),
   * the lookups the upstream is resolved with. */
  CHECK(addr_add(&nl, "vt-p", AF_INET, "192.168.42.1", 24, false) == 0);
  struct route rt = {AF_INET, "192.168.42.0/24", "vt-p",       "192.168.42.1",
                     97,      RTPROT_STATIC,     RT_SCOPE_LINK};
  CHECK(route_replace(&nl, &rt) == 0);
  CHECK(route_replace(&nl, &rt) == 0);
  CHECK(route_del(&nl, &rt) == 0);
  CHECK(route_del(&nl, &rt) == 0);
  struct route def = {AF_INET, NULL, "vt-p", NULL, 1031, 0, RT_SCOPE_LINK};
  CHECK(route_replace(&nl, &def) == 0);
  char oif[IF_NAMESIZE];
  CHECK(route_default_oif(&nl, AF_INET, 1031, oif) == 0 &&
        !strcmp(oif, "vt-p"));
  CHECK(route_default_oif(&nl, AF_INET, 1032, oif) == -ENOENT);
  int table = 0;
  CHECK(route_iface_table(&nl, AF_INET, "vt-p", &table) == 0 && table == 1031);
  CHECK(route_iface_table(&nl, AF_INET, "vt-h", &table) == -ENOENT);
  struct route r6 = {AF_INET6, "2001:db8:1:2::5/128", "vt-p", NULL, 0, 0, 0};
  CHECK(route_replace(&nl, &r6) == 0);

  /* Rules in every shape the AP writes, each idempotent. */
  struct rule to = {AF_INET, NULL, "192.168.42.0/24", NULL, NULL, 254,
                    7000,    false};
  struct rule from_ap = {AF_INET, NULL, NULL, "vt-p", NULL, 1031, 7010, false};
  struct rule sink = {AF_INET6, NULL, "2001:db8:1:2::/64", "vt-h", NULL, 0,
                      7001,     true};
  struct rule link = {AF_INET6, NULL, NULL, NULL, "vt-p", 254, 7002, false};
  CHECK(rule_add(&nl, &to) == 0 && rule_add(&nl, &to) == 0);
  CHECK(rule_add(&nl, &from_ap) == 0 && rule_add(&nl, &from_ap) == 0);
  CHECK(rule_add(&nl, &sink) == 0 && rule_add(&nl, &sink) == 0);
  CHECK(rule_add(&nl, &link) == 0);
  CHECK(rule_exists(&nl, &to) && rule_exists(&nl, &from_ap));
  CHECK(rule_exists(&nl, &sink) && rule_exists(&nl, &link));
  struct rule other_iif = from_ap;
  other_iif.iif = "vt-h";
  CHECK(!rule_exists(&nl, &other_iif));
  CHECK(rule_add(&nl, &other_iif) == 0);
  CHECK(rule_del_prio(&nl, AF_INET, 7010) == 0);
  CHECK(!rule_exists(&nl, &from_ap) && !rule_exists(&nl, &other_iif));
  CHECK(rule_exists(&nl, &to));
  CHECK(rule_del_prio(&nl, AF_INET, 7010) == 0);

  /* A routed AP's sets: IPv4 7000 and 7010, NAT66 those and 7002, a shared
   * /64 the 7001 sink on top; rules_del takes a family's back out. */
  rules_del(&nl, AF_INET);
  rules_del(&nl, AF_INET6);
  struct upstream ups = {.table = 1031};
  struct subnet sn;
  CHECK(subnet_from_gw("192.168.42.1", &sn));
  struct v6 v6 = {.mode = V6_NAT66, .net = "2001:db8:1:2::/64", .up = "vt-h"};
  CHECK(rules_add(&nl, &ups, &sn, &v6, true) == 0);
  struct rule want[] = {
      {AF_INET, NULL, "192.168.42.0/24", NULL, NULL, 254, 7000, false},
      {AF_INET, NULL, NULL, "ap0", NULL, 1031, 7010, false},
      {AF_INET6, NULL, "2001:db8:1:2::/64", NULL, NULL, 254, 7000, false},
      {AF_INET6, NULL, NULL, "ap0", NULL, 1031, 7010, false},
      {AF_INET6, NULL, NULL, NULL, "ap0", 254, 7002, false},
  };
  for (int i = 0; i < 5; i++)
    CHECK(rule_exists(&nl, &want[i]));
  /* An upstream switch takes 7010 alone, the return path stays. */
  rules_del_upstream(&nl);
  CHECK(!rule_exists(&nl, &want[1]) && !rule_exists(&nl, &want[3]));
  CHECK(rule_exists(&nl, &want[0]) && rule_exists(&nl, &want[2]) &&
        rule_exists(&nl, &want[4]));
  ups.table = 1032;
  CHECK(rules_add(&nl, &ups, &sn, &v6, true) == 0);
  struct rule moved4 = want[1], moved6 = want[3];
  moved4.table = moved6.table = 1032;
  CHECK(rule_exists(&nl, &moved4) && rule_exists(&nl, &moved6));
  CHECK(!rule_exists(&nl, &want[1]) && !rule_exists(&nl, &want[3]));
  rules_del_upstream(&nl);
  ups.table = 1031;
  CHECK(rules_add(&nl, &ups, &sn, &v6, true) == 0);
  CHECK(!rule_exists(&nl, &sink));
  v6.mode = V6_SHARED;
  CHECK(rules_add(&nl, &ups, NULL, &v6, true) == 0);
  CHECK(rule_exists(&nl, &sink));
  rules_del(&nl, AF_INET6);
  for (int i = 2; i < 5; i++)
    CHECK(!rule_exists(&nl, &want[i]));
  CHECK(!rule_exists(&nl, &sink) && rule_exists(&nl, &want[0]));
  rules_del(&nl, AF_INET);
  CHECK(!rule_exists(&nl, &want[0]) && !rule_exists(&nl, &want[1]));

  /* netd's default-network rule, bare, then behind a per-app uid range at a
   * higher precedence that must be skipped. Only uid 0 is mapped in this
   * namespace, so the kernel refuses Android 15's 0-2147483647 range here;
   * that one is checked on a phone. */
  CHECK(netd_default_table(&nl, AF_INET, &table) == -ENOENT);
  /* No rule, no main default, no known name: none, and nothing half filled. */
  struct upstream up;
  CHECK(upstream_resolve(&nl, "auto", &up) < 0 && !up.table && !up.iface[0]);
  if (!ip_bin()) {
    fprintf(stderr, "check: no iproute2 ip, netd rules skipped\n");
    goto proxy;
  }
  CHECK(ip("rule", "add", "fwmark", "0x0/0xffff", "iif", "lo", "lookup",
           "1031") == 0);
  CHECK(netd_default_table(&nl, AF_INET, &table) == 0 && table == 1031);
  CHECK(ip("rule", "flush", NULL, NULL, NULL, NULL, NULL, NULL) == 0);
  const char *bare[] = {ip_bin(), "rule",   "add",        "pref",
                        "22000",  "fwmark", "0x0/0xffff", "iif",
                        "lo",     "lookup", "1031",       NULL};
  const char *per_app[] = {ip_bin(), "rule",       "add",  "pref", "21000",
                           "fwmark", "0x0/0xffff", "iif",  "lo",   "uidrange",
                           "0-0",    "lookup",     "1099", NULL};
  CHECK(run_quiet(bare) == 0 && run_quiet(per_app) == 0);
  CHECK(netd_default_table(&nl, AF_INET, &table) == 0 && table == 1031);
  if (real_root) {
    /* Android 15+: the default network itself as a range over every uid. */
    const char *all_uids[] = {ip_bin(), "rule",     "add",          "pref",
                              "21500",  "fwmark",   "0x0/0xffff",   "iif",
                              "lo",     "uidrange", "0-2147483647", "lookup",
                              "1033",   NULL};
    CHECK(run_quiet(all_uids) == 0);
    CHECK(netd_default_table(&nl, AF_INET, &table) == 0 && table == 1033);
    const char *del[] = {ip_bin(), "rule", "del", "pref", "21500", NULL};
    CHECK(run_quiet(del) == 0);
  }

  CHECK(upstream_resolve(&nl, "auto", &up) == 0 && up.table == 1031 &&
        !strcmp(up.iface, "vt-p"));
  CHECK(upstream_resolve(&nl, "vt-p", &up) == 0 && up.table == 1031);

  /* No upstream: 7000 alone. rule_exists compares tables, so it cannot see the
   * rule a table 0 would make, which the kernel gives a table of its own. */
  struct upstream none = {0};
  CHECK(rules_add(&nl, &none, &sn, NULL, true) == 0);
  CHECK(rule_exists(&nl, &want[0]));
  const char *show[] = {ip_bin(), "rule", "show", "pref", "7010", NULL};
  char shown[256];
  CHECK(run_capture(show, shown, sizeof(shown)) == 0 && !shown[0]);
  rules_del(&nl, AF_INET);

  /* The tiers, on interfaces the names decide about. */
  static const char *const names[][2] = {
      {"wlan9", "vt-w"}, {"rmnet9", "vt-r"}, {"swlan9", "vt-s"}};
  for (int i = 0; i < 3; i++) {
    CHECK(link_add_veth(&nl, names[i][0], names[i][1], -1, mac, 1508) == 0);
    CHECK(link_set_up(&nl, names[i][0], true) == 0);
    CHECK(link_set_up(&nl, names[i][1], true) == 0);
    CHECK(wait_running(names[i][0], true));
  }
  CHECK(ip("rule", "flush", NULL, NULL, NULL, NULL, NULL, NULL) == 0);
  CHECK(upstream_resolve(&nl, "auto", &up) < 0);
  /* A sharing interface is never picked by the scan, and an IPv6-only name
   * match, the IMS bearer, is not picked at all. */
  struct route tether = {AF_INET, NULL, "swlan9", NULL, 1050, 0, RT_SCOPE_LINK};
  struct route ims = {AF_INET6, NULL, "rmnet9", NULL, 1060, 0, 0};
  CHECK(route_replace(&nl, &tether) == 0 && route_replace(&nl, &ims) == 0);
  CHECK(upstream_resolve(&nl, "auto", &up) < 0);
  /* The scan, in the order of its patterns. */
  struct route data = {AF_INET, NULL, "rmnet9", NULL, 1061, 0, RT_SCOPE_LINK};
  CHECK(route_replace(&nl, &data) == 0);
  CHECK(upstream_resolve(&nl, "auto", &up) == 0 && up.table == 1061 &&
        !strcmp(up.iface, "rmnet9"));
  struct route wifi = {AF_INET, NULL, "wlan9", NULL, 1062, 0, RT_SCOPE_LINK};
  CHECK(route_replace(&nl, &wifi) == 0);
  CHECK(upstream_resolve(&nl, "auto", &up) == 0 && up.table == 1062 &&
        !strcmp(up.iface, "wlan9"));
  /* No carrier: its routes stay, it is still not an upstream. */
  CHECK(link_set_up(&nl, "vt-w", false) == 0 && wait_running("wlan9", false));
  CHECK(upstream_resolve(&nl, "auto", &up) == 0 && up.table == 1061);
  CHECK(link_set_up(&nl, "vt-w", true) == 0 && wait_running("wlan9", true));
  /* The main table's default beats the scan... */
  struct route main_def = {AF_INET,       NULL, "vt-h",       NULL,
                           RT_TABLE_MAIN, 0,    RT_SCOPE_LINK};
  CHECK(route_replace(&nl, &main_def) == 0);
  CHECK(upstream_resolve(&nl, "auto", &up) == 0 && up.table == RT_TABLE_MAIN &&
        !strcmp(up.iface, "vt-h"));
  /* ...and netd's rule beats that, unless it points at a sharing interface. */
  bare[10] = "1050";
  CHECK(run_quiet(bare) == 0);
  CHECK(upstream_resolve(&nl, "auto", &up) == 0 && up.table == RT_TABLE_MAIN);
  CHECK(rule_del_prio(&nl, AF_INET, 22000) == 0);
  bare[10] = "1031";
  CHECK(run_quiet(bare) == 0);
  CHECK(upstream_resolve(&nl, "auto", &up) == 0 && up.table == 1031);
  CHECK(rule_del_prio(&nl, AF_INET, 22000) == 0);
  CHECK(route_del(&nl, &main_def) == 0);

  /* -o: in the list's order, no excludes, and nothing outside the list. */
  CHECK(upstream_resolve(&nl, "rmnet9,wlan9", &up) == 0 && up.table == 1061);
  CHECK(upstream_resolve(&nl, "wlan9, rmnet9", &up) == 0 && up.table == 1062);
  CHECK(upstream_resolve(&nl, "nope0,rmnet9", &up) == 0 && up.table == 1061);
  CHECK(upstream_resolve(&nl, "swlan9", &up) == 0 && up.table == 1050);
  CHECK(upstream_resolve(&nl, "nope0", &up) < 0 && !up.table && !up.iface[0]);
  CHECK(upstream_resolve(&nl, "vt-h", &up) < 0);
  CHECK(link_set_up(&nl, "vt-w", false) == 0 && wait_running("wlan9", false));
  CHECK(upstream_resolve(&nl, "wlan9", &up) < 0);
  CHECK(upstream_resolve(&nl, "wlan9,rmnet9", &up) == 0 && up.table == 1061);

  /* The app's list: what -o would accept, an IPv6 default included, without
   * what this project, Droidspaces and USB Arsenal create. */
  static const char *const own[] = {"ap0",    "vap-br0", "vap-v0", "vaplan0",
                                    "ds-br0", "ua-usb",  "ua-gw",  "dummy9"};
  for (int i = 0; i < 8; i++) {
    char peer[IF_NAMESIZE];
    snprintf(peer, sizeof(peer), "vt-o%d", i);
    CHECK(link_add_veth(&nl, own[i], peer, -1, mac, 1508) == 0);
    CHECK(link_set_up(&nl, own[i], true) == 0);
    struct route r = {AF_INET, NULL, own[i], NULL, 1070 + i, 0, RT_SCOPE_LINK};
    CHECK(route_replace(&nl, &r) == 0);
  }
  /* rmnet9 keeps its IPv6 default alone, as the IMS bearer has. */
  CHECK(route_del(&nl, &data) == 0);
  char listed[512] = "";
  CHECK(interfaces_output(listed, sizeof(listed)) == 0);
  CHECK(strstr(listed, "wlan9:no-ip\n") && strstr(listed, "rmnet9:no-ip\n") &&
        strstr(listed, "swlan9:no-ip\n") && strstr(listed, "vt-p:"));
  CHECK(!strstr(listed, "vt-h") && !strstr(listed, "lo:"));
  for (int i = 0; i < 8; i++)
    CHECK(!strstr(listed, own[i]));

  /* No default anywhere: a split-tunnel VPN's wide route counts, a subnet does
   * not, however the interface is pinned. */
  struct route lan = {AF_INET, "10.9.0.0/16", "vt-p", NULL, 1040,
                      0,       RT_SCOPE_LINK};
  CHECK(route_del(&nl, &def) == 0 && route_replace(&nl, &lan) == 0);
  CHECK(route_iface_table(&nl, AF_INET, "vt-p", &table) == -ENOENT);
  CHECK(upstream_resolve(&nl, "vt-p", &up) < 0);
  struct route split = {AF_INET, "0.0.0.0/5", "vt-p",       NULL,
                        1041,    0,           RT_SCOPE_LINK};
  CHECK(route_replace(&nl, &split) == 0);
  CHECK(route_iface_table(&nl, AF_INET, "vt-p", &table) == 0 && table == 1041);
  CHECK(upstream_resolve(&nl, "vt-p", &up) == 0 && up.table == 1041);
  CHECK(route_del(&nl, &split) == 0);
  snprintf(up.iface, sizeof(up.iface), "v4-rmnet_data1");
  CHECK(!strcmp(upstream_v6_iface(&up), "rmnet_data1"));

proxy:
  /* The firewall rules against the kernel's own ip_tables, where there is
   * one (a phone; desktop kernels are nftables only). This namespace's
   * tables are its own, the phone's firewall is never touched. */
  if (ipt_rules_present(AF_INET, "vt-p", NULL) < 0) {
    fprintf(stderr, "check: no legacy ip_tables, iptables live test skipped\n");
  } else {
    for (int fam = AF_INET; fam; fam = fam == AF_INET ? AF_INET6 : 0) {
      const char *net =
          fam == AF_INET ? "192.168.42.0/24" : "fd76:6170:2a::/64";
      CHECK(ipt_rules_present(fam, "vt-p", NULL) == 0);
      CHECK(ipt_forward_accept(fam, "vt-p", true) == 0);
      CHECK(ipt_forward_accept(fam, "vt-p", true) == 0);
      CHECK(ipt_rules_present(fam, "vt-p", NULL) == 1);
      if (ipt_nat_available(fam)) {
        CHECK(ipt_masquerade(fam, net, true) == 0);
        CHECK(ipt_masquerade(fam, net, true) == 0);
        CHECK(ipt_rules_present(fam, "vt-p", net) == 1);
        CHECK(ipt_masquerade(fam, net, false) == 0);
        CHECK(ipt_rules_present(fam, "vt-p", net) == 0);
      } else {
        fprintf(stderr, "check: no %s nat table here\n",
                fam == AF_INET ? "IPv4" : "IPv6");
      }
      CHECK(ipt_forward_accept(fam, "vt-p", false) == 0);
      CHECK(ipt_rules_present(fam, "vt-p", NULL) == 0);
    }
  }

  /* NDP proxy entries. */
  CHECK(neigh_proxy(&nl, true, "2001:db8:1:2::5", "vt-p") == 0);
  CHECK(neigh_proxy(&nl, true, "2001:db8:1:2::5", "vt-p") == 0);
  CHECK(neigh_proxy(&nl, false, "2001:db8:1:2::5", "vt-p") == 0);
  CHECK(neigh_proxy(&nl, false, "2001:db8:1:2::5", "vt-p") == 0);

  test_ttl_bpf();

  CHECK(link_del(&nl, "vt-h") == 0 && link_del(&nl, "vt-h") == 0);
  CHECK(if_nametoindex("vt-p") == 0);
  CHECK(link_del(&nl, "vt-br0") == 0);
  nl_close(&nl);
}

/* In a child: the namespaces are its own, and its failures come back as its
 * exit code. Skipped where unprivileged namespaces are not allowed. */
void test_netlink_in_netns(void) {
  fflush(NULL);
  pid_t pid = fork();
  if (pid == 0) {
    /* Its own count: failures before the fork are the parent's to report. */
    failed = 0;
    if (map_root() < 0)
      _exit(77);
    test_netlink();
    _exit(failed ? 1 : 0);
  }
  int st;
  waitpid(pid, &st, 0);
  if (WIFEXITED(st) && WEXITSTATUS(st) == 77)
    fprintf(stderr, "check: no unprivileged namespaces, netlink skipped\n");
  else if (!WIFEXITED(st) || WEXITSTATUS(st) != 0)
    failed++;
}
