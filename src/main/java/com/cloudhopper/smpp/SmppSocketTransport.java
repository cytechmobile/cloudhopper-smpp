package com.cloudhopper.smpp;

import io.netty.channel.EventLoopGroup;
import io.netty.channel.IoEventLoopGroup;
import io.netty.channel.IoHandlerFactory;
import io.netty.channel.epoll.Epoll;
import io.netty.channel.epoll.EpollIoHandler;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.uring.IoUring;
import io.netty.channel.uring.IoUringIoHandler;

public enum SmppSocketTransport {
    IO_URING, EPOLL, NIO;

    public static SmppSocketTransport automatic() {
        if (IoUring.isAvailable()) {
            return IO_URING;
        }
        return Epoll.isAvailable() ? EPOLL : NIO;
    }

    public static SmppSocketTransport select(String mode) {
        return switch (mode) {
            case "auto" -> automatic();
            case "io_uring" -> requireAvailable(IO_URING, mode, IoUring.unavailabilityCause());
            case "epoll" -> requireAvailable(EPOLL, mode, Epoll.unavailabilityCause());
            case "nio" -> NIO;
            default -> throw new IllegalArgumentException("smppTransport|error|reason:unknownTransport|expected:auto,io_uring,epoll,nio");
        };
    }

    private static SmppSocketTransport requireAvailable(SmppSocketTransport transport, String mode, Throwable cause) {
        if (cause != null) {
            throw new IllegalStateException("smppTransport|error|reason:unavailable|transport:" + mode, cause);
        }
        return transport;
    }

    public static SmppSocketTransport forGroup(EventLoopGroup group) {
        if (group instanceof IoEventLoopGroup ioGroup) {
            if (ioGroup.isIoType(IoUringIoHandler.class)) {
                return IO_URING;
            }
            if (ioGroup.isIoType(EpollIoHandler.class)) {
                return EPOLL;
            }
        }
        return NIO;
    }

    public IoHandlerFactory newIoHandlerFactory() {
        return switch (this) {
            case IO_URING -> IoUringIoHandler.newFactory();
            case EPOLL -> EpollIoHandler.newFactory();
            case NIO -> NioIoHandler.newFactory();
        };
    }
}
