package com.org.agendamento.controller;

import com.org.agendamento.infrastructure.entity.Barbeiro;
import com.org.agendamento.infrastructure.entity.Cliente;
import com.org.agendamento.infrastructure.entity.Servico;
import com.org.agendamento.infrastructure.entity.PerfilUsuario;
import com.org.agendamento.infrastructure.repository.AgendamentoRepository;
import com.org.agendamento.infrastructure.repository.BarbeiroRepository;
import com.org.agendamento.infrastructure.repository.ClienteRepository;
import com.org.agendamento.infrastructure.repository.ServicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ApiHttpIntegrationTest {

    private static final String TELEFONE = "81977777777";
    private static final String SENHA = "senha-http";

    @LocalServerPort
    private int port;

    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ClienteRepository clienteRepository;
    @Autowired private BarbeiroRepository barbeiroRepository;
    @Autowired private ServicoRepository servicoRepository;
    @Autowired private AgendamentoRepository agendamentoRepository;

    private Cliente cliente;
    private Barbeiro barbeiro;
    private Servico servico;

    @BeforeEach
    void prepararDados() {
        agendamentoRepository.deleteAll();
        clienteRepository.deleteAll();
        barbeiroRepository.deleteAll();
        servicoRepository.deleteAll();

        cliente = clienteRepository.save(Cliente.builder()
                .nome("Cliente HTTP")
                .telefone(TELEFONE)
                .senha(passwordEncoder.encode(SENHA))
                .perfil(PerfilUsuario.ADMIN)
                .build());
        barbeiro = barbeiroRepository.save(Barbeiro.builder().nome("Barbeiro HTTP").ativo(true).build());
        servico = servicoRepository.save(Servico.builder().servico("Barba").valor(new java.math.BigDecimal("25.00")).build());
    }

    @Test
    void deveCriarEConsultarAgendamentoPorHttp() throws Exception {
        LocalDateTime horario = LocalDateTime.now().plusDays(3).withSecond(0).withNano(0);
        String payload = String.format(
                "{\"clienteId\":%d,\"servicoId\":%d,\"barbeiroId\":%d,\"horario\":\"%s\"}",
                cliente.getId(), servico.getId(), barbeiro.getId(), horario);
        String authorization = "Basic " + Base64.getEncoder().encodeToString((TELEFONE + ":" + SENHA).getBytes());
        HttpClient client = HttpClient.newHttpClient();

        HttpResponse<String> created = client.send(HttpRequest.newBuilder(URI.create(url("/agendamento")))
                .header("Authorization", authorization)
                .header("Content-Type", "application/json")
                .header("Origin", "http://localhost:5173")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build(), HttpResponse.BodyHandlers.ofString());

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.body()).contains("\"status\":\"AGUARDANDO\"");
        assertThat(created.headers().firstValue("Access-Control-Allow-Origin").orElse(null))
                .isEqualTo("http://localhost:5173");

        HttpResponse<String> agenda = client.send(HttpRequest.newBuilder(URI.create(url("/agendamento?data=" + horario.toLocalDate())))
                .header("Authorization", authorization)
                .GET()
                .build(), HttpResponse.BodyHandlers.ofString());

        assertThat(agenda.statusCode()).isEqualTo(200);
        assertThat(agenda.body()).contains("Cliente HTTP", "Barba", "Barbeiro HTTP");
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
