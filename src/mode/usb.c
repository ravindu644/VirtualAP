/* The USB port as another client port on the managed bridge.
 * Copyright (C) 2026 ravindu644
 * SPDX-License-Identifier: GPL-3.0-or-later */
#include "internal.h"
#include "mode/mode.h"

#include <dirent.h>
#include <errno.h>
#include <limits.h>
#include <net/if.h>
#include <stdbool.h>
#include <stdio.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>

#include "cli/cli.h"
#include "core/core.h"
#include "net/net.h"
#include "virtualap.h"

/* Android's one gadget. The config and function names in it are the USB
 * HAL's; ncm is what a Pixel exposes and what macOS reads without a driver. */
#define GADGET "/config/usb_gadget/g1"
#define GADGET_CONFIGS GADGET "/configs"
#define GADGET_FUNCS GADGET "/functions"
#define GADGET_UDC GADGET "/UDC"
#define LINK_MAX 32
#define USB_PATH 1024

/* The NCM function and the interface it creates. Android creates ncm.gs9
 * with ifname ncm0 for its own USB tethering; reusing it keeps one USB
 * network on the host, not a second one next to Android's. */
struct ncm {
  char func[64];
  char ifname[IF_NAMESIZE];
};

static void trim(char *s) {
  size_t n = strlen(s);
  while (n && (s[n - 1] == '\n' || s[n - 1] == '\r' || s[n - 1] == ' ' ||
               s[n - 1] == '\t'))
    s[--n] = '\0';
}

static int read_str(const char *path, char *out, size_t size) {
  out[0] = '\0';
  int n = read_file(path, out, size);
  if (n >= 0)
    trim(out);
  return n;
}

static bool concrete(const char *ifname) {
  return *ifname && !strchr(ifname, '%') && !strchr(ifname, ' ') &&
         strcmp(ifname, "(unnamed net_device)");
}

/* The configuration Android's adb function is in. A gadget with no config
 * has nothing to link a function into. */
static bool config_adb(const char *config) {
  char dir[USB_PATH];
  snprintf(dir, sizeof(dir), "%s/%s", GADGET_CONFIGS, config);
  DIR *d = opendir(dir);
  if (!d)
    return false;
  bool adb = false;
  struct dirent *e;
  while (!adb && (e = readdir(d))) {
    if (strncmp(e->d_name, "function", 8))
      continue;
    char path[USB_PATH * 2], target[PATH_MAX];
    snprintf(path, sizeof(path), "%s/%s", dir, e->d_name);
    ssize_t n = readlink(path, target, sizeof(target) - 1);
    if (n < 0)
      continue;
    target[n] = '\0';
    adb = strstr(target, "ffs.adb") != NULL;
  }
  closedir(d);
  return adb;
}

static int find_config(char out[NAME_MAX + 1]) {
  DIR *d = opendir(GADGET_CONFIGS);
  if (!d)
    return -1;
  char first[NAME_MAX + 1] = "";
  struct dirent *e;
  while ((e = readdir(d))) {
    if (e->d_name[0] == '.')
      continue;
    char path[USB_PATH];
    snprintf(path, sizeof(path), "%s/%s", GADGET_CONFIGS, e->d_name);
    struct stat st;
    if (stat(path, &st) < 0 || !S_ISDIR(st.st_mode))
      continue;
    if (!first[0])
      snprintf(first, sizeof(first), "%s", e->d_name);
    if (!config_adb(e->d_name))
      continue;
    if (strlen(e->d_name) > NAME_MAX)
      continue;
    memcpy(out, e->d_name, strlen(e->d_name) + 1);
    closedir(d);
    return 0;
  }
  closedir(d);
  if (!first[0])
    return -1;
  memcpy(out, first, strlen(first) + 1);
  return 0;
}

/* The NCM function, preferring one with a concrete ifname, then Android's
 * own ncm%d (ncm.gs9), then its usb%d fallback. The format resolves when the
 * function is linked, so the actual name is read back then. */
static int find_ncm(struct ncm *out) {
  DIR *d = opendir(GADGET_FUNCS);
  char best[64] = "";
  int best_rank = 0;
  if (d) {
    struct dirent *e;
    while ((e = readdir(d))) {
      if (strncmp(e->d_name, "ncm.", 4) ||
          strlen(e->d_name) >= sizeof(out->func))
        continue;
      char path[USB_PATH], ifname[IF_NAMESIZE];
      snprintf(path, sizeof(path), "%s/%s/ifname", GADGET_FUNCS, e->d_name);
      if (read_str(path, ifname, sizeof(ifname)) < 0)
        continue;
      int rank = concrete(ifname)             ? 3
                 : !strncmp(ifname, "ncm", 3) ? 2
                 : !strncmp(ifname, "usb", 3) ? 1
                                              : 0;
      if (rank > best_rank) {
        best_rank = rank;
        memcpy(best, e->d_name, strlen(e->d_name) + 1);
        if (concrete(ifname)) {
          memcpy(out->func, e->d_name, strlen(e->d_name) + 1);
          memcpy(out->ifname, ifname, strlen(ifname) + 1);
          closedir(d);
          return 0;
        }
      }
    }
    closedir(d);
  }
  if (best_rank) {
    memcpy(out->func, best, strlen(best) + 1);
    out->ifname[0] = '\0';
    return 0;
  }

  /* No native NCM function. Make one with the format Android's own uses;
   * the kernel picks ncm0 or the next free ncmN when it is linked. */
  char path[USB_PATH * 2], ifname_path[USB_PATH * 4];
  snprintf(path, sizeof(path), "%s/ncm.vap", GADGET_FUNCS);
  bool created = mkdir(path, 0777) == 0;
  if (!created && errno != EEXIST) {
    vap_warn("Cannot create a USB NCM function: %s.", strerror(errno));
    return -1;
  }
  snprintf(ifname_path, sizeof(ifname_path), "%s/ifname", path);
  if (read_str(ifname_path, out->ifname, sizeof(out->ifname)) < 0 ||
      !concrete(out->ifname)) {
    if (write_file(ifname_path, "ncm%d\n") < 0) {
      vap_warn("Cannot name the USB NCM interface: %s.", strerror(errno));
      if (created)
        rmdir(path);
      return -1;
    }
    out->ifname[0] = '\0';
  }
  snprintf(out->func, sizeof(out->func), "ncm.vap");
  return 0;
}

/* The config link to func, if one is there, or the lowest free functionN. */
static int find_link(const char *config, const char *func, char out[LINK_MAX],
                     bool *linked) {
  char dir[USB_PATH];
  snprintf(dir, sizeof(dir), "%s/%s", GADGET_CONFIGS, config);
  DIR *d = opendir(dir);
  if (d) {
    struct dirent *e;
    while ((e = readdir(d))) {
      if (strncmp(e->d_name, "function", 8) || strlen(e->d_name) >= LINK_MAX)
        continue;
      char path[USB_PATH * 2], target[PATH_MAX];
      snprintf(path, sizeof(path), "%s/%s", dir, e->d_name);
      ssize_t n = readlink(path, target, sizeof(target) - 1);
      if (n < 0)
        continue;
      target[n] = '\0';
      const char *base = strrchr(target, '/');
      if (base && !strcmp(base + 1, func)) {
        memcpy(out, e->d_name, strlen(e->d_name) + 1);
        *linked = true;
        closedir(d);
        return 0;
      }
    }
    closedir(d);
  }
  for (int i = 0; i < LINK_MAX; i++) {
    char path[USB_PATH * 2];
    snprintf(path, sizeof(path), "%s/function%d", dir, i);
    struct stat st;
    if (lstat(path, &st) < 0) {
      snprintf(out, LINK_MAX, "function%d", i);
      *linked = false;
      return 0;
    }
  }
  return -1;
}

static int read_func_ifname(const char *func, char out[IF_NAMESIZE]) {
  char path[USB_PATH * 2];
  snprintf(path, sizeof(path), "%s/%s/ifname", GADGET_FUNCS, func);
  out[0] = '\0';
  if (read_str(path, out, IF_NAMESIZE) < 0 || !concrete(out)) {
    out[0] = '\0';
    return -1;
  }
  return 0;
}

/* A linked NCM function's netdev. The orphan of a previous unlink can be
 * down with no carrier, so only a carrier counts. */
static int scan_usb_iface(char out[IF_NAMESIZE]) {
  DIR *d = opendir("/sys/class/net");
  if (!d)
    return 0;
  struct dirent *e;
  while ((e = readdir(d))) {
    if (strncmp(e->d_name, "ncm", 3) && strncmp(e->d_name, "usb", 3))
      continue;
    if (strlen(e->d_name) >= IF_NAMESIZE)
      continue;
    char path[USB_PATH * 2], carrier[8];
    snprintf(path, sizeof(path), "/sys/class/net/%s/carrier", e->d_name);
    if (read_str(path, carrier, sizeof(carrier)) < 0 || strcmp(carrier, "1"))
      continue;
    unsigned idx = if_nametoindex(e->d_name);
    if (!idx)
      continue;
    memcpy(out, e->d_name, strlen(e->d_name) + 1);
    closedir(d);
    return (int)idx;
  }
  closedir(d);
  return 0;
}

static bool carrier_up(const char *ifname) {
  char path[USB_PATH * 2], c[8];
  snprintf(path, sizeof(path), "/sys/class/net/%s/carrier", ifname);
  return read_str(path, c, sizeof(c)) >= 0 && !strcmp(c, "1");
}

static int wait_usb_iface(const char *func, char out[IF_NAMESIZE]) {
  for (int i = 0; i < 50; i++) {
    char actual[IF_NAMESIZE];
    if (read_func_ifname(func, actual) == 0) {
      snprintf(out, IF_NAMESIZE, "%s", actual);
      unsigned idx = if_nametoindex(actual);
      if (idx)
        return (int)idx;
    }
    int idx = scan_usb_iface(out);
    if (idx)
      return idx;
    usleep(100 * 1000);
  }
  return 0;
}

static int read_udc(char *out, size_t size) {
  return read_str(GADGET_UDC, out, size);
}

static int set_udc(const char *udc) {
  /* configfs ignores a zero-byte write, so unbinding needs the newline the
   * shell's `echo > UDC` writes; a name is trimmed either way. */
  char line[80];
  snprintf(line, sizeof(line), "%s\n", udc);
  return write_file(GADGET_UDC, line);
}

/* The controller name, from UDC or the class directory when Android has left
 * the gadget unbound. */
static int udc_name(char out[64]) {
  if (read_str(GADGET_UDC, out, 64) >= 0 && *out)
    return 0;
  DIR *d = opendir("/sys/class/udc");
  if (!d)
    return -1;
  int ret = -1;
  struct dirent *e;
  while ((e = readdir(d))) {
    if (e->d_name[0] == '.' || strlen(e->d_name) >= 64)
      continue;
    memcpy(out, e->d_name, strlen(e->d_name) + 1);
    ret = 0;
    break;
  }
  closedir(d);
  return ret;
}

static int rebind_udc(void) {
  char udc[64];
  if (udc_name(udc) < 0)
    return -1;
  if (set_udc("") < 0)
    return -1;
  usleep(100 * 1000);
  if (set_udc(udc) < 0)
    return -1;
  char now[64];
  for (int i = 0; i < 60; i++) {
    if (read_udc(now, sizeof(now)) >= 0 && !strcmp(now, udc))
      return 0;
    usleep(100 * 1000);
  }
  return -1;
}

/* Link func into config and make the host see it. Adding a function to a
 * bound UDC answers EINVAL, so the UDC is unbound around the symlink. */
static int add_link(const char *config, const char *func, const char *link) {
  char path[PATH_MAX], target[PATH_MAX], udc[64], cwd[PATH_MAX];
  char dir[USB_PATH];
  snprintf(dir, sizeof(dir), "%s/%s", GADGET_CONFIGS, config);
  snprintf(path, sizeof(path), "%s/%s", dir, link);
  snprintf(target, sizeof(target), "../../../../usb_gadget/g1/functions/%s",
           func);
  if (read_udc(udc, sizeof(udc)) < 0)
    udc[0] = '\0';
  if (*udc)
    set_udc("");
  usleep(100 * 1000);
  /* configfs resolves the relative target from the caller's cwd, not from
   * the link's directory; Android's HAL creates its links with the config
   * as cwd, and a link made from / points above the configfs root. */
  bool here = getcwd(cwd, sizeof(cwd)) != NULL;
  int ret = -1;
  for (int i = 0; i < 2 && ret < 0; i++) {
    if (chdir(dir) == 0) {
      ret = symlink(target, path) < 0 ? -1 : 0;
      if (here)
        chdir(cwd);
    }
    if (ret < 0) {
      usleep(100 * 1000);
      if (*udc)
        set_udc("");
      usleep(100 * 1000);
    }
  }
  if (*udc) {
    /* The USB HAL can bind the UDC itself while it is empty; its EINVAL is
     * not a failed link. What matters is the symlink and the port coming
     * back, and the monitor retries the second when it is late. */
    set_udc(udc);
    char now[64];
    for (int i = 0; i < 60; i++) {
      if (read_udc(now, sizeof(now)) >= 0 && !strcmp(now, udc))
        break;
      usleep(100 * 1000);
    }
  }
  return ret;
}

/* The reverse. The ncm.vap function itself stays, so the next start does not
 * have to create it, but its netdev goes with the unlink. */
static void del_link(const char *config, const char *link) {
  char path[PATH_MAX], udc[64];
  snprintf(path, sizeof(path), "%s/%s/%s", GADGET_CONFIGS, config, link);
  struct stat sb;
  /* A start that failed before the symlink still leaves its wanted name in
   * the state; do not churn the UDC for a link that is not there. */
  if (lstat(path, &sb) < 0)
    return;
  if (read_udc(udc, sizeof(udc)) < 0)
    udc[0] = '\0';
  if (*udc && set_udc("") < 0)
    return;
  usleep(100 * 1000);
  unlink(path);
  if (*udc)
    set_udc(udc);
}

bool usb_tether_wanted(const struct vap_opts *o) {
  return o && !strcmp(o->usb_tether, "1");
}

/* What the app greys the switch out on: a gadget, a config, and an NCM
 * function the kernel can back. A function can be created when the module is
 * loaded even if Android has not asked for one yet. */
bool usb_tether_supported(void) {
  char config[NAME_MAX + 1];
  if (access(GADGET_UDC, F_OK) < 0 || find_config(config) < 0)
    return false;
  /* Asking for the function is also how a kernel that has NCM but has not
   * been asked for it yet is told apart from one without configfs NCM. The
   * function is harmless until a config links it. */
  struct ncm ncm;
  return find_ncm(&ncm) == 0;
}

/* Put the USB port on bridge. st is the run.state being written; the keys it
 * adds are what the monitor and stop use, so a USB reset can be repaired
 * without guessing which function was ours. 0, or -1 after logging why. The
 * hotspot itself is not failed: a USB port that is not there yet waits for
 * the monitor. */
int usb_tether_start(const struct vap_opts *o, struct nl *nl,
                     const char *bridge, struct state *st) {
  if (!usb_tether_wanted(o))
    return 0;
  if (!usb_tether_supported()) {
    vap_warn("USB tethering is not supported by this kernel or USB setup.");
    return -1;
  }
  char config[NAME_MAX + 1];
  if (find_config(config) < 0) {
    vap_warn("USB tethering: no USB configuration to attach to.");
    return -1;
  }
  struct ncm ncm;
  if (find_ncm(&ncm) < 0)
    return -1;
  char link[LINK_MAX];
  bool linked;
  if (find_link(config, ncm.func, link, &linked) < 0) {
    vap_warn("USB tethering: no free function slot in the USB configuration.");
    return -1;
  }

  bool was_owned = !strcmp(state_get(st, "usb_owned"), "1");
  bool owned = !linked || was_owned;
  state_set(st, "usb_config", config);
  state_set(st, "usb_link", link);
  state_set(st, "usb_func", ncm.func);
  state_set(st, "usb_iface", "");
  state_set(st, "usb_owned", owned ? "1" : "0");
  state_set(st, "usb_pending", "1");
  state_save(VAP_STATE, st);
  if (!linked && add_link(config, ncm.func, link) < 0) {
    vap_warn("USB tethering: could not link %s into the USB configuration.",
             ncm.func);
    return -1;
  }

  char udc[64];
  if (read_udc(udc, sizeof(udc)) < 0)
    udc[0] = '\0';
  if (!*udc) {
    rebind_udc();
    if (read_udc(udc, sizeof(udc)) < 0)
      udc[0] = '\0';
  }
  if (!*udc) {
    vap_log("USB tethering: waiting for the USB port to be connected.");
    return 0;
  }
  int idx = wait_usb_iface(ncm.func, ncm.ifname);
  if (!idx) {
    vap_warn("USB tethering: the NCM interface did not appear.");
    return -1;
  }
  /* Android's stopTethering rebinds the gadget and can leave our function
   * linked but inactive, so give it one more bind. No carrier only means no
   * host is plugged in: the port still belongs on the bridge for when one is. */
  if (!carrier_up(ncm.ifname)) {
    rebind_udc();
    idx = wait_usb_iface(ncm.func, ncm.ifname);
    if (!idx) {
      vap_warn("USB tethering: the NCM interface did not reappear.");
      return -1;
    }
    if (!carrier_up(ncm.ifname))
      vap_log("USB tethering: waiting for a USB host on %s.", ncm.ifname);
  }

  struct addr_info addrs[8];
  bool had_ip = addr_list(nl, AF_INET, idx, addrs, 8) > 0;
  /* A link Android left behind with no tethering address is safe for us to
   * own and remove on stop; one with an address is Android's, so leave it. */
  if (linked && !was_owned && !had_ip)
    owned = true;
  state_set(st, "usb_owned", owned ? "1" : "0");
  addr_flush(nl, ncm.ifname, AF_INET, false);
  addr_flush(nl, ncm.ifname, AF_INET6, true);
  if (link_set_up(nl, ncm.ifname, true) < 0 ||
      link_set_master(nl, ncm.ifname, bridge) < 0) {
    vap_warn("USB tethering: could not put %s on %s.", ncm.ifname, bridge);
    if (owned)
      del_link(config, link);
    return -1;
  }
  if (had_ip)
    vap_warn("Android USB tethering is on. Turn it off so the container "
             "serves the USB client.");
  state_set(st, "usb_native", had_ip ? "1" : "0");
  state_set(st, "usb_iface", ncm.ifname);
  state_set(st, "usb_pending", "0");
  state_save(VAP_STATE, st);
  vap_log("USB tethering on %s (%s).", ncm.ifname, bridge);
  return 0;
}

/* A USB reset or a screen unlock can rebuild Android's configuration and
 * drop the link. This runs on the monitor's beat: put the recorded port back
 * on the bridge, or re-link it when it disappeared. */
void usb_tether_ensure(const struct vap_opts *o) {
  if (!usb_tether_wanted(o) || !usb_tether_supported())
    return;
  struct state st;
  if (!state_load(VAP_STATE, &st))
    return;
  const char *iface = state_get(&st, "usb_iface");
  const char *config = state_get(&st, "usb_config");
  const char *link = state_get(&st, "usb_link");
  const char *func = state_get(&st, "usb_func");
  char found[LINK_MAX];
  bool linked = false;
  bool have_link = *config && *link && *func &&
                   find_link(config, func, found, &linked) == 0 && linked;
  char udc[64];
  if (read_udc(udc, sizeof(udc)) < 0)
    udc[0] = '\0';
  /* A missing carrier is the host's cable, not our repair: an unplugged port
   * stays bridged and comes back by itself. Only a missing link, netdev or
   * UDC means Android rebuilt the gadget. */
  if (!*iface || !have_link || !if_nametoindex(iface) || !*udc) {
    if (!*udc && have_link && *iface && if_nametoindex(iface))
      rebind_udc();
    struct nl nl;
    if (nl_open(&nl) < 0)
      return;
    usb_tether_start(o, &nl, VAP_BRIDGE, &st);
    nl_close(&nl);
    return;
  }
  struct nl nl;
  if (nl_open(&nl) < 0)
    return;
  link_set_up(&nl, iface, true);
  /* Android's tethering service can put its own address back while the
   * native switch is on; the container's DHCP only works without it. The
   * app reads usb_native and stops the native service by root. */
  int idx = (int)if_nametoindex(iface);
  struct addr_info addrs[8];
  bool native = idx && addr_list(&nl, AF_INET, idx, addrs, 8) > 0;
  const char *was = state_get(&st, "usb_native");
  if (native != (was && *was == '1')) {
    state_set(&st, "usb_native", native ? "1" : "0");
    state_save(VAP_STATE, &st);
  }
  addr_flush(&nl, iface, AF_INET, false);
  addr_flush(&nl, iface, AF_INET6, true);
  link_set_master(&nl, iface, VAP_BRIDGE);
  nl_close(&nl);
}

/* Off the bridge, and, when the link was ours, out of the USB configuration
 * so the host sees the port go away rather than an interface with no DHCP. */
void usb_tether_stop(void) {
  struct state st;
  if (!state_load(VAP_STATE, &st))
    return;
  const char *iface = state_get(&st, "usb_iface");
  if (*iface) {
    struct nl nl;
    if (nl_open(&nl) == 0) {
      link_set_master(&nl, iface, NULL);
      link_set_up(&nl, iface, false);
      nl_close(&nl);
    }
  }
  if (strcmp(state_get(&st, "usb_owned"), "1"))
    return;
  const char *config = state_get(&st, "usb_config");
  const char *link = state_get(&st, "usb_link");
  if (*config && *link)
    del_link(config, link);
}
