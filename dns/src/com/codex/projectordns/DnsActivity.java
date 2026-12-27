package com.codex.projectordns;

import android.app.Activity;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.net.IDN;
import java.util.Locale;

public class DnsActivity extends Activity {
    private TextView status;
    private EditText hostname;

    private int dp(int value) {
        return (int) (getResources().getDisplayMetrics().density * value + 0.5f);
    }

    private TextView text(String value, int size, int color) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setPadding(0, dp(8), 0, dp(8));
        return v;
    }

    private Button button(String label, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(20);
        b.setAllCaps(false);
        b.setOnClickListener(listener);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(64));
        p.setMargins(0, dp(8), 0, dp(8));
        b.setLayoutParams(p);
        return b;
    }

    private void refresh() {
        String mode = Settings.Global.getString(getContentResolver(), "private_dns_mode");
        String host = Settings.Global.getString(getContentResolver(), "private_dns_specifier");
        String label;
        if ("hostname".equals(mode)) label = "DNS privado: " + (host == null ? "?" : host);
        else if ("off".equals(mode)) label = "DNS privado desligado (DNS da rede)";
        else label = "DNS automático (DNS da rede)";
        status.setText("Configuração atual: " + label);
        if (host != null && !host.isEmpty()) hostname.setText(host);
    }

    private void setMode(String mode) {
        try {
            if (!Settings.Global.putString(getContentResolver(), "private_dns_mode", mode))
                throw new IllegalStateException("O sistema recusou a alteração");
            refresh();
            Toast.makeText(this, "DNS atualizado", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Falha ao configurar DNS: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void setHostname(String input) {
        input = input.trim().toLowerCase(Locale.ROOT);
        try {
            if (input.contains(":") || input.contains("/") || !input.contains("."))
                throw new IllegalArgumentException("Digite apenas um nome de host, sem https://, porta ou IP");
            String host = IDN.toASCII(input);
            if (host.length() > 253 || !host.matches("[a-z0-9-]+(\\.[a-z0-9-]+)+"))
                throw new IllegalArgumentException("Nome de host inválido");
            if (!Settings.Global.putString(getContentResolver(), "private_dns_specifier", host) ||
                !Settings.Global.putString(getContentResolver(), "private_dns_mode", "hostname"))
                throw new IllegalStateException("O sistema recusou a alteração");
            refresh();
            Toast.makeText(this, "DNS privado configurado", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void saveHostname() {
        setHostname(hostname.getText().toString());
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(20, 24, 32));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(80), dp(52), dp(80), dp(52));
        scroll.addView(root);
        root.addView(text("Configurar DNS", 34, Color.WHITE));
        status = text("", 22, Color.rgb(190, 220, 255));
        root.addView(status);
        root.addView(text("DNS privado (DNS-over-TLS) permite usar um provedor de bloqueio de anúncios. Informe o nome de host fornecido pelo seu serviço de DNS.", 20, Color.LTGRAY));
        hostname = new EditText(this);
        hostname.setSingleLine(true);
        hostname.setHint("Ex.: dns.adguard-dns.com");
        hostname.setHintTextColor(Color.GRAY);
        hostname.setTextColor(Color.WHITE);
        hostname.setTextSize(22);
        hostname.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        root.addView(hostname, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(66)));
        root.addView(button("Usar este provedor DNS privado", v -> saveHostname()));
        root.addView(button("Usar AdGuard DNS (bloqueia anúncios)", v -> setHostname("dns.adguard-dns.com")));
        root.addView(button("Automático (DNS da rede)", v -> setMode("opportunistic")));
        root.addView(button("Desligar DNS privado (DNS da rede)", v -> setMode("off")));
        root.addView(text("Para DNS privado, use um nome de host. Endereços IP de um DNS local devem ser configurados no roteador ou na rede Wi-Fi.", 17, Color.LTGRAY));
        setContentView(scroll);
        refresh();
        hostname.clearFocus();
    }
}
