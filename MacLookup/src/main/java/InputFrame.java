import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.awt.Font;
import java.net.http.HttpResponse;

public class InputFrame extends JFrame {
    private Font font = new Font("Arial", Font.PLAIN, 10);
    private JTextField macField;
    private JTextArea resultArea;
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public InputFrame() {
        setTitle("MAC Address Lookup");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        setSize(500, 200);

        JPanel inputPanel = new JPanel();
        inputPanel.add(new JLabel("Введите MAC-адрес(любой формат):"));
        macField = new JTextField(25);
        inputPanel.add(macField);

        JButton lookupButton = new JButton("Поиск");
        lookupButton.addActionListener(new LookupAction());
        inputPanel.add(lookupButton);
        add(inputPanel, BorderLayout.NORTH);

        resultArea = new JTextArea();
        resultArea.setEditable(false);
        add(new JScrollPane(resultArea), BorderLayout.CENTER);
        resultArea.setFont(font);
    }

    private class LookupAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String mac = macField.getText().trim();
            if (mac.length() < 6) {
                resultArea.setText("MAC должен содержать минимум 6 символов.");
                return;
            }

            String url = "https://api.maclookup.app/v2/macs/" + mac;
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    JsonNode root = objectMapper.readTree(response.body());

                    if (root.path("found").asBoolean(false)) {
                        JsonNode macData = root;
                        String company = macData.path("company").asText("Неизвестно");
                        String address = macData.path("address").asText("");
                        String country = macData.path("country").asText("");
                        StringBuilder info = new StringBuilder("\n________________________________________\n");
                        info.append("Компания: ").append(company).append("\n");
                        if (!address.isEmpty()) info.append("Адрес: ").append(address).append("\n");
                        if (!country.isEmpty()) info.append("Страна: ").append(country).append("\n");
                        resultArea.append(info.toString());
                    } else {
                        resultArea.append("\n❌ MAC не найден в базе данных API.");
                    }
                } else if (response.statusCode() == 429) {
                    resultArea.append("\n⚠️ Слишком много запросов. Подождите минуту.");
                } else {
                    resultArea.append("\n❌ Ошибка API: " + response.statusCode());
                }
            } catch (Exception ex) {
                resultArea.append("\n❌ Ошибка: " + ex.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new InputFrame().setVisible(true);
        });
    }
}
