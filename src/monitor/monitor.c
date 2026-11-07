/* The poll loop of Droidspaces' route monitor (network.c) and USB-Arsenal's
 * tether daemon (tether.c), in one process with no threads: rtnetlink
 * events, a signalfd and the ICMPv6 socket of the client discovery.
 * Copyright (C) 2026 ravindu644 <droidcasts@protonmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later */
#include "monitor/monitor.h"
#include "internal.h"

#include <errno.h>
#include <fcntl.h>
#include <net/if.h>
#include <poll.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/signalfd.h>
#include <sys/socket.h>
#include <time.h>
#include <unistd.h>

#include "cmd/cmd.h"
#include "core/core.h"
#include "mode/mode.h"
#include "radio/radio.h"

/* Quiet for 200 ms after the last event before looking, so a burst (netd
 * swapping a network rewrites dozens of rules) costs one reprobe; a second
 * at most, so a steady trickle cannot hold it off. */
#define DEBOUNCE_MS 200
#define DEBOUNCE_MAX_MS 1000
/* A look every 3 s regardless: netd rewrites iptables without a netlink
 * event, and the shared /64's clients are pinged and the connected devices
 * counted on the same beat. */
#define BEAT_MS 3000
/* The app's receiver, the one the boot module's service.sh names too. */
#define APP_RECEIVER "com.virtualap.app/.HotspotBootReceiver"
/* Known IPv6 clients are re-installed and pruned every 20 beats. */
#define REFRESH_BEATS 20

/* -a. Android puts the Wi-Fi driver into suspend mode at every screen off,
 * and MediaTek's takes the AP's BSS in with the phone's own, where the
 * firmware drops what clients multicast: Router Solicitations, DHCPv6, mDNS.
 * So it is taken back out on every beat, not once. MediaTek's driver returns
 * at once when it is already out; Broadcom's sets its power saving again each
 * time, which is why this is off unless asked for. Nothing is put back at the
 * stop: Android asks again at the next screen off. Not for a hotspot whose
 * hostapd died, which the monitor outlives. The supplicant's answer never
 * comes back, so what is logged is the asking, once each time it changes. */
static void keep_awake(const struct vap_opts *o) {
  static int last = 1;
  if (strcmp(o->wifi_awake, "1") || pidfile_ours(HOSTAPD_PID, "hostapd") <= 0)
    return;
  int ret = wifi_awake(o->phy_iface) < 0 ? -1 : 0;
  if (ret == last)
    return;
  last = ret;
  if (ret < 0)
    vap_warn("Could not ask the WiFi driver to stay out of suspend mode: no "
             "wpa_supplicant on %s (is WiFi on?).",
             o->phy_iface);
  else
    vap_log("Asked the WiFi driver to stay out of suspend mode while the AP "
            "runs.");
}

static long long now_ms(void) {
  struct timespec ts;
  clock_gettime(CLOCK_MONOTONIC, &ts);
  return ts.tv_sec * 1000LL + ts.tv_nsec / 1000000;
}

/* Links, addresses, routes and rules, both families: everything a network
 * switch or a netd restart touches. */
static int open_events(void) {
  int fd = socket(AF_NETLINK, SOCK_RAW | SOCK_CLOEXEC | SOCK_NONBLOCK,
                  NETLINK_ROUTE);
  if (fd < 0)
    return -1;
  struct sockaddr_nl sa = {.nl_family = AF_NETLINK,
                           .nl_groups = RTMGRP_LINK | RTMGRP_IPV4_IFADDR |
                                        RTMGRP_IPV4_ROUTE | RTMGRP_IPV6_IFADDR |
                                        RTMGRP_IPV6_ROUTE};
  if (bind(fd, (struct sockaddr *)&sa, sizeof(sa)) < 0) {
    close(fd);
    return -1;
  }
  /* Rule groups are past the 32-bit mask. */
  int groups[] = {RTNLGRP_IPV4_RULE, RTNLGRP_IPV6_RULE};
  for (int i = 0; i < 2; i++)
    setsockopt(fd, SOL_NETLINK, NETLINK_ADD_MEMBERSHIP, &groups[i],
               sizeof(groups[i]));
  return fd;
}

/* True when anything arrived; an overrun (ENOBUFS) counts, since events
 * were lost. */
static bool drain(int fd) {
  char buf[8192];
  bool any = false;
  for (;;) {
    ssize_t n = recv(fd, buf, sizeof(buf), 0);
    if (n > 0) {
      any = true;
      continue;
    }
    if (n < 0 && errno == ENOBUFS) {
      any = true;
      continue;
    }
    return any;
  }
}

/* The discovery socket a shared /64 depends on. Without one the prefix must
 * not be advertised: clients would get addresses nothing routes back. */
static int discovery(struct nl *nl, const struct vap_opts *o,
                     struct routed *r) {
  if (r->v6.mode != V6_SHARED)
    return -1;
  int fd = v6disc_open(&r->v6);
  if (fd < 0)
    ipv6_off(nl, o, r, "client discovery could not start");
  return fd;
}

/* A managed AP's container stopped or restarted. */
static void watch_container(const struct vap_opts *o) {
  /* A replug that keeps failing is tried one beat later each time, up to a
   * minute apart, so its errors do not fill ap.log. */
  static int wait, misses;
  if (managed_plugged()) {
    wait = misses = 0;
    return;
  }
  if (wait > 0) {
    wait--;
    return;
  }
  pid_t pid = ds_container_pid(o->container);
  if (!pid)
    return; /* stopped: nothing to plug into until it is back */
  if (managed_replug(o, pid) < 0)
    wait = misses < 20 ? ++misses : 20;
  else
    misses = 0;
}

/* What the app's notification shows changed: a device joined or left, or
 * hostapd died. Only a broadcast reaches an app that is closed, and its
 * receiver asks status itself, so this carries nothing. cmd is what am runs,
 * without the shell. Detached, because it returns when the receiver is done,
 * which is a cold start of the app away. Where the root manager breaks cmd,
 * the count waits for the app to be opened, as it did before this.
 * ponytail: a hostapd that is alive and not answering holds each beat for the
 * control socket's second; count from its events if that ever shows. */
static void tell_app(void) {
  static int last;
  int n = pidfile_ours(HOSTAPD_PID, "hostapd") > 0 ? hostapd_clients() : -1;
  if (n == last)
    return;
  const char *const argv[] = {"/system/bin/cmd",
                              "activity",
                              "broadcast",
                              "--include-stopped-packages",
                              "-n",
                              APP_RECEIVER,
                              NULL};
  /* One that could not be sent is tried again on the next beat. */
  if (run_detached(argv) == 0)
    last = n;
}

/* ap0 vanished under a standalone AP: the Wi-Fi driver was unloaded (Wi-Fi
 * switched off by hand), which takes the interface and the radio with it.
 * Start the hotspot again from scratch, as a restart does, in a process of
 * its own: start stops this monitor, so it cannot run in it. */
static void revive(const struct vap_opts *o) {
  pid_t monitor = getpid();
  if (fork() != 0)
    return;
  /* The monitor blocked SIGTERM for its signalfd and ignored SIGHUP; the
   * daemons the new start forks must not inherit either. */
  sigset_t none;
  sigemptyset(&none);
  sigprocmask(SIG_SETMASK, &none, NULL);
  signal(SIGHUP, SIG_DFL);
  while (getppid() == monitor)
    usleep(100 * 1000);
  /* The framework is still in the middle of switching the radio off. */
  sleep(2);
  struct vap_opts again = *o;
  int rc = cmd_start(&again);
  if (rc == 0)
    vap_log("The Wi-Fi driver was unloaded - the hotspot started again.");
  _exit(rc ? 1 : 0);
}

static void run(const struct vap_opts *o, struct routed *r, int ev, int sig,
                int ready) {
  struct nl nl = {-1, 0};
  if ((r && nl_open(&nl) < 0) || pidfile_write(MONITOR_PID, getpid()) < 0)
    _exit(1);
  int v6 = r ? discovery(&nl, o, r) : -1;
  vap_log("Monitor running (PID %d).", (int)getpid());
  keep_awake(o);
  if (write(ready, "1", 1) < 0)
    _exit(1);
  close(ready);

  long long beat = now_ms(), due = 0, first = 0;
  int beats = 0;
  bool revived = false;
  for (;;) {
    long long t = now_ms(), until = beat + BEAT_MS;
    if (due && due < until)
      until = due;
    /* A negative fd is skipped by poll. */
    struct pollfd p[3] = {{ev, POLLIN, 0}, {sig, POLLIN, 0}, {v6, POLLIN, 0}};
    int wait = until > t ? (int)(until - t) : 0;
    if (poll(p, 3, wait) < 0 && errno != EINTR)
      break;
    if (p[1].revents)
      break; /* SIGTERM or SIGINT: stop owns the teardown. */
    if (p[0].revents && drain(ev)) {
      long long t2 = now_ms();
      if (!due)
        first = t2;
      due = t2 + DEBOUNCE_MS;
      if (due > first + DEBOUNCE_MAX_MS)
        due = first + DEBOUNCE_MAX_MS;
    }
    if (v6 >= 0 && p[2].revents)
      v6disc_read(v6, &nl, &r->v6);
    t = now_ms();
    bool look = (due && t >= due) || t >= beat + BEAT_MS;
    if (!look)
      continue;
    due = 0;
    /* A stop whose signal it missed, or an AP gone under it: nothing left
     * to keep right, and putting rules back would only leak them. */
    if (access(VAP_STATE, F_OK) < 0)
      break;
    if (!if_nametoindex(AP_IFACE)) {
      /* Standalone mode owns the radio, so its AP is worth bringing back. */
      revived = !strcmp(o->standalone, "1");
      break;
    }
    if (!r) {
      watch_container(o);
    } else if (reprobe(&nl, o, r)) {
      /* A new /64 (or none): a new discovery socket, nothing known. */
      if (v6 >= 0)
        close(v6);
      v6disc_reset();
      v6 = discovery(&nl, o, r);
    }
    if (t >= beat + BEAT_MS) {
      beat = t;
      tell_app();
      keep_awake(o);
      if (v6 >= 0) {
        if (++beats % REFRESH_BEATS == 0)
          v6disc_refresh();
        v6disc_ping(v6);
      }
    }
  }
  unlink(MONITOR_PID);
  if (revived)
    revive(o);
  _exit(0);
}

static void spawn_failed(const struct routed *r) {
  vap_warn("Could not start the monitor: %s.",
           r ? "the AP will not follow upstream changes"
             : "a container restart will leave the clients without a LAN");
}

int monitor_spawn(const struct vap_opts *o, struct routed *r) {
  int pfd[2];
  if (pipe2(pfd, O_CLOEXEC) < 0)
    return -1;
  fflush(stdout);
  pid_t pid = fork();
  if (pid < 0) {
    close(pfd[0]);
    close(pfd[1]);
    spawn_failed(r);
    return -1;
  }
  if (pid == 0) {
    close(pfd[0]);
    /* Off the app's pipe and out of its session: the app waits for the
     * start's output to end, and that must not wait for us. */
    setsid();
    int null = open("/dev/null", O_RDWR | O_CLOEXEC);
    dup2(null, STDIN_FILENO);
    dup2(null, STDOUT_FILENO);
    dup2(null, STDERR_FILENO);
    /* The start's lock is the parent's to give back. */
    vap_unlock();
    signal(SIGHUP, SIG_IGN);
    sigset_t set;
    sigemptyset(&set);
    sigaddset(&set, SIGTERM);
    sigaddset(&set, SIGINT);
    sigprocmask(SIG_BLOCK, &set, NULL);
    int sig = signalfd(-1, &set, SFD_CLOEXEC | SFD_NONBLOCK);
    /* Events matter to a routed AP; a managed one only needs the beat. */
    int ev = r ? open_events() : -1;
    if (sig < 0 || (r && ev < 0))
      _exit(1);
    run(o, r, ev, sig, pfd[1]);
  }
  close(pfd[1]);
  char c;
  ssize_t n = read(pfd[0], &c, 1);
  close(pfd[0]);
  if (n != 1) {
    spawn_failed(r);
    return -1;
  }
  return 0;
}

void monitor_stop(void) {
  pid_t pid = pidfile_ours(MONITOR_PID, "virtualap");
  pidfile_kill(MONITOR_PID, "virtualap");
  /* It may be in the middle of a reprobe that waits on netd's xtables lock;
   * unlike hostapd it holds no firmware state, so it can be killed outright
   * rather than left to put back what the teardown removes. */
  if (pid > 0 && kill(pid, 0) == 0)
    kill(pid, SIGKILL);
}
