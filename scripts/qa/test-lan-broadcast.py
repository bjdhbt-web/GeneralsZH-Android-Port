#!/usr/bin/env python3
"""POSIX socket regression for the LAN discovery receive strategy (not an Android device test)."""
from contextlib import ExitStack
import socket

with ExitStack() as stack:
    def udp():
        return stack.enter_context(socket.socket(socket.AF_INET, socket.SOCK_DGRAM))
    unicast, broadcast, sender = udp(), udp(), udp()
    unicast.bind(("127.0.0.1", 0))
    port = unicast.getsockname()[1]
    unicast.settimeout(0.25)
    sender.bind(("127.0.0.1", 0))
    sender.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
    sender.sendto(b"old-discovery", ("255.255.255.255", port))
    try:
        unicast.recvfrom(1024)
        raise AssertionError("Unexpected broadcast on old unicast-only socket")
    except socket.timeout:
        pass
    broadcast.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    broadcast.bind(("255.255.255.255", port))
    broadcast.settimeout(2)
    sender.sendto(b"new-discovery", ("255.255.255.255", port))
    assert broadcast.recvfrom(1024)[0] == b"new-discovery"
    sender.sendto(b"direct", ("127.0.0.1", port))
    assert unicast.recvfrom(1024)[0] == b"direct"
    broadcast.close()
    reopened = udp()
    reopened.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    reopened.bind(("255.255.255.255", port))
    reopened.settimeout(2)
    sender.sendto(b"reopened", ("255.255.255.255", port))
    assert reopened.recvfrom(1024)[0] == b"reopened"
print("PASS: LAN limited broadcast + unicast + receiver re-open (POSIX host)")
