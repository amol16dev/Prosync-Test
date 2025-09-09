package com.example.prosyncip;


import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;

public class NetworkUtils {

    // Get client IP range for a given server IP
    public static String getClientIPRange(String serverIP) {
        if (serverIP == null || serverIP.isEmpty()) {
            return "N/A"; // or any placeholder
        }
        try {
            NetworkInterface ni = NetworkInterface.getByInetAddress(InetAddress.getByName(serverIP));
            if (ni != null) {
                for (InterfaceAddress addr : ni.getInterfaceAddresses()) {
                    if (addr.getAddress().getHostAddress().equals(serverIP)) {
                        short prefixLength = addr.getNetworkPrefixLength();

                        // Calculate usable IP range based on subnet
                        long mask = 0xffffffffL << (32 - prefixLength);
                        long serverLong = ipToLong(serverIP);
                        long networkLong = serverLong & mask;
                        long broadcastLong = networkLong | ~mask;

                        String startIP = longToIp(networkLong + 1);
                        String endIP = longToIp(broadcastLong - 1);

                        return startIP + " - " + endIP;
                    }
                }
            }
        } catch (Exception e) {
            // fallback to /24
        }

        // Default /24 subnet fallback
        String[] parts = serverIP.split("\\.");
        return parts[0] + "." + parts[1] + "." + parts[2] + ".1 - " +
                parts[0] + "." + parts[1] + "." + parts[2] + ".254";
    }

    private static long ipToLong(String ip) {
        String[] parts = ip.split("\\.");
        return ((long) Integer.parseInt(parts[0]) << 24) +
                ((long) Integer.parseInt(parts[1]) << 16) +
                ((long) Integer.parseInt(parts[2]) << 8) +
                (long) Integer.parseInt(parts[3]);
    }

    private static String longToIp(long ip) {
        return ((ip >> 24) & 0xFF) + "." +
                ((ip >> 16) & 0xFF) + "." +
                ((ip >> 8) & 0xFF) + "." +
                (ip & 0xFF);
    }
}
