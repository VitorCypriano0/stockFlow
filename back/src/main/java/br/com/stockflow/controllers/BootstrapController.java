package br.com.stockflow.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class BootstrapController {

    private static final String API_PADRAO = "http://localhost:8080";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @FXML
    private TextField apiUrlField;

    @FXML
    private TextField empresaNomeField;

    @FXML
    private TextField nomeField;

    @FXML
    private TextField cpfField;

    @FXML
    private TextField emailField;

    @FXML
    private TextField telefoneField;

    @FXML
    private PasswordField senhaField;

    @FXML
    private PasswordField chaveField;

    @FXML
    private Button criarButton;

    @FXML
    private Label statusLabel;

    @FXML
    private void initialize() {
        apiUrlField.setText(API_PADRAO);
        statusLabel.setText("A chave só é enviada no cabeçalho da chamada ao servidor.");
    }

    @FXML
    private void enviarFormulario() {
        BootstrapForm formulario;
        try {
            formulario = lerFormulario();
        } catch (IllegalArgumentException erro) {
            mostrarErro(erro.getMessage());
            return;
        }

        criarButton.setDisable(true);
        statusLabel.setText("Enviando solicitação…");
        Task<BootstrapResult> task = new Task<>() {
            @Override
            protected BootstrapResult call() throws Exception {
                return criarAdministrador(formulario);
            }
        };
        task.setOnSucceeded(event -> finalizarComSucesso(task.getValue()));
        task.setOnFailed(event -> finalizarComErro(task.getException()));

        Thread thread = new Thread(task, "stockflow-bootstrap-request");
        thread.setDaemon(true);
        thread.start();
    }

    private BootstrapForm lerFormulario() {
        String apiUrl = apiUrlField.getText().trim();
        String empresa = empresaNomeField.getText().trim();
        String nome = nomeField.getText().trim();
        String cpf = cpfField.getText().trim();
        String email = emailField.getText().trim();
        String senha = senhaField.getText();
        String chave = chaveField.getText();

        if (apiUrl.isBlank() || empresa.isBlank() || nome.isBlank() || cpf.isBlank()
                || email.isBlank() || senha.isBlank() || chave.isBlank()) {
            throw new IllegalArgumentException("Preencha todos os campos obrigatórios.");
        }
        if (senha.length() < 8) {
            throw new IllegalArgumentException("A senha deve ter pelo menos 8 caracteres.");
        }
        return new BootstrapForm(
                apiUrl,
                empresa,
                nome,
                cpf,
                email,
                telefoneField.getText().trim(),
                senha,
                chave
        );
    }

    private BootstrapResult criarAdministrador(BootstrapForm formulario) throws Exception {
        String baseUrl = formulario.apiUrl().replaceAll("/+$", "");
        String endpoint = baseUrl.endsWith("/api")
                ? baseUrl + "/bootstrap/admin"
                : baseUrl + "/api/bootstrap/admin";
        URI uri = URI.create(endpoint);
        String json = objectMapper.writeValueAsString(new BootstrapRequestBody(
                formulario.empresaNome(),
                formulario.nome(),
                formulario.cpf(),
                formulario.email(),
                formulario.telefone(),
                formulario.senha()
        ));
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("X-Bootstrap-Key", formulario.chave())
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode body = response.body().isBlank()
                ? objectMapper.createObjectNode()
                : objectMapper.readTree(response.body());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException(mensagemErro(body, response.statusCode()));
        }
        return new BootstrapResult(
                body.path("empresaNome").asText("empresa"),
                body.path("administradorEmail").asText(formulario.email())
        );
    }

    private String mensagemErro(JsonNode body, int status) {
        if (body.hasNonNull("mensagem")) {
            return body.get("mensagem").asText();
        }
        if (body.hasNonNull("message")) {
            return body.get("message").asText();
        }
        if (body.hasNonNull("detail")) {
            return body.get("detail").asText();
        }
        return switch (status) {
            case 401, 403 -> "A chave de bootstrap informada não é válida.";
            case 409 -> "Já existe um administrador no sistema. O bootstrap só funciona uma vez.";
            case 503 -> "O servidor está com o bootstrap desabilitado. Configure APP_BOOTSTRAP_KEY.";
            default -> "O servidor respondeu com erro HTTP " + status + ". Verifique o endereço e os dados enviados.";
        };
    }

    private void finalizarComSucesso(BootstrapResult resultado) {
        statusLabel.setText("Configuração concluída para " + resultado.empresaNome() + ".");
        senhaField.clear();
        chaveField.clear();
        criarButton.setDisable(false);

        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Bootstrap concluído");
        alerta.setHeaderText("Empresa e administrador criados");
        alerta.setContentText("Acesse o StockFlow com " + resultado.administradorEmail() + ".");
        alerta.showAndWait();
    }

    private void finalizarComErro(Throwable erro) {
        criarButton.setDisable(false);
        String mensagem = erro == null || erro.getMessage() == null
                ? "Não foi possível concluir o bootstrap."
                : erro.getMessage();
        statusLabel.setText("Falha ao criar a configuração inicial.");
        mostrarErro(mensagem);
    }

    private void mostrarErro(String mensagem) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Não foi possível concluir");
        alerta.setHeaderText("Falha na configuração inicial");
        alerta.setContentText(mensagem);
        alerta.showAndWait();
    }

    private record BootstrapForm(
            String apiUrl,
            String empresaNome,
            String nome,
            String cpf,
            String email,
            String telefone,
            String senha,
            String chave
    ) {
    }

    private record BootstrapRequestBody(
            String empresaNome,
            String nome,
            String cpf,
            String email,
            String telefone,
            String senha
    ) {
    }

    private record BootstrapResult(String empresaNome, String administradorEmail) {
    }
}
