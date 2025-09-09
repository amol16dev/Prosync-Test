package com.example.prosyncip;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.net.NetworkInterface;
import java.net.InetAddress;
import java.util.Enumeration;

public class MainActivity extends AppCompatActivity {
    private TextView outputText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button analyzeButton = findViewById(R.id.analyzeButton);
        outputText = findViewById(R.id.outputText);

        analyzeButton.setOnClickListener(v -> analyzeNetwork());
    }

    private void analyzeNetwork() {
        StringBuilder result = new StringBuilder();

        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);

            String primaryIP = null;
            String connectionType = "unknown";
            boolean hotspotDetected = false;
            String hotspotIP = null;

            // Get all network interfaces
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();

                if (!ni.isUp() || ni.isLoopback()) continue;

                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (!address.isLoopbackAddress() && address.getHostAddress().indexOf(':') < 0) {
                        String ip = address.getHostAddress();
                        String interfaceName = ni.getName();

                        // Check for hotspot interfaces
                        if (interfaceName.equals("wlan2") || interfaceName.equals("wlan1") ||
                                interfaceName.equals("ap0") || interfaceName.equals("softap0")) {
                            hotspotDetected = true;
                            hotspotIP = ip;
                        }

                        // Set primary IP (prefer wlan0 over others)
                        if (primaryIP == null || interfaceName.equals("wlan0")) {
                            if (!interfaceName.equals("wlan2") && !interfaceName.equals("ap0")) {
                                primaryIP = ip;
                            }
                        }
                    }
                }
            }

            // Detect connection type
            Network activeNetwork = cm.getActiveNetwork();
            if (activeNetwork != null) {
                NetworkCapabilities caps = cm.getNetworkCapabilities(activeNetwork);
                if (caps != null) {
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        connectionType = "wifi";
                    } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                        connectionType = "mobile";
                    }
                }
            }

            // Override connection type if hotspot detected
            if (hotspotDetected) {
                connectionType = "hotspotProvider";
                primaryIP = hotspotIP;
            }

            // Output results
            result.append("=== Network Configuration Analysis ===\n");
            result.append("Connection Type: ").append(connectionType).append("\n");
            result.append("Is Providing Hotspot: ").append(hotspotDetected).append("\n");
            result.append("💡 Recommended Server IP: ").append(primaryIP).append("\n");
            result.append("👥 Clients should connect to: ").append(primaryIP).append("\n");

            // Show all available network interfaces
            result.append("--- All Network Interfaces ---\n");
            interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();

                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr.getHostAddress().indexOf(':') < 0) { // IPv4 only
                        result.append("Interface: ").append(ni.getName())
                                .append(" -> IP: ").append(addr.getHostAddress()).append("\n");
                    }
                }
            }
            result.append("\n");

            // Add guidance with IP range using NetworkUtils
            result.append("=== Connection Guidance ===\n");
            result.append(getGuidance(connectionType, primaryIP));

        } catch (Exception e) {
            result.append("Error: ").append(e.getMessage());
        }

        outputText.setText(result.toString());
    }

    private String getGuidance(String type, String ip) {
        if (ip == null || ip.isEmpty()) {
            return "❌ No network connection detected";
        }
        String clientRange = NetworkUtils.getClientIPRange(ip);
        switch (type) {

            case "wifi":
                return "✅ You're connected to Wi-Fi!\n🎯 Use this IP for your server: " + ip +
                        "\n📶 Clients will connect to: " + ip +
                        "\n⚠️ Client IP range will be: " + clientRange;
            case "hotspotProvider":
                return "✅ You're providing hotspot!\n🎯 Use this IP for your server: " + ip +
                        "\n📱 Clients will connect to: " + ip +
                        "\n⚠️ Client IP range will be: " + clientRange;
            case "mobile":
                return "📱 Using mobile data\n🎯 Server IP: " + ip +
                        "\n⚠️ Enable hotspot for clients to connect";
            default:
                return "🔄 Connection detected\n🎯 Server IP: " + ip;
        }
    }
}
