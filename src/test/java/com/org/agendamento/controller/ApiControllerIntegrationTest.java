package com.org.agendamento.controller;

import com.org.agendamento.infrastructure.entity.Agendamento;
import com.org.agendamento.infrastructure.entity.Barbeiro;
import com.org.agendamento.infrastructure.entity.Cliente;
import com.org.agendamento.infrastructure.entity.Servico;
import com.org.agendamento.infrastructure.repository.AgendamentoRepository;
import com.org.agendamento.infrastructure.repository.BarbeiroRepository;
import com.org.agendamento.infrastructure.repository.ClienteRepository;
import com.org.agendamento.infrastructure.repository.ServicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiControllerIntegrationTest {

    private static final String TELEFONE = "81999999999";
    private static final String SENHA = "senha-segura";

    @Autowired private MockMvc mockMvc;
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
                .nome("Cliente Teste")
                .telefone(TELEFONE)
                .senha(passwordEncoder.encode(SENHA))
                .build());
        barbeiro = barbeiroRepository.save(Barbeiro.builder().nome("Barbeiro Teste").ativo(true).build());
        servico = servicoRepository.save(Servico.builder().servico("Corte").valor(new java.math.BigDecimal("35.00")).build());
    }

    @Test
    void deveCadastrarAutenticarEListarClienteSemExporSenha() throws Exception {
        mockMvc.perform(post("/cliente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Novo Cliente","telefone":"81988888888","senha":"senha-nova"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Novo Cliente"))
                .andExpect(jsonPath("$.senha").doesNotExist());

        mockMvc.perform(post("/cliente/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"telefone":"81988888888","senha":"senha-nova"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telefone").value("81988888888"));

        mockMvc.perform(get("/cliente").with(httpBasic(TELEFONE, SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].telefone").value(TELEFONE));
    }

    @Test
    void deveExecutarFluxoDeAgendamentoStatusECancelamento() throws Exception {
        LocalDateTime horario = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        String payload = String.format(
                "{\"clienteId\":%d,\"servicoId\":%d,\"barbeiroId\":%d,\"horario\":\"%s\"}",
                cliente.getId(), servico.getId(), barbeiro.getId(), horario);

        mockMvc.perform(post("/agendamento")
                        .with(httpBasic(TELEFONE, SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AGUARDANDO"))
                .andExpect(jsonPath("$.cliente.id").value(cliente.getId()))
                .andExpect(jsonPath("$.servico.id").value(servico.getId()))
                .andExpect(jsonPath("$.barbeiro.id").value(barbeiro.getId()));

        Agendamento agendamento = agendamentoRepository.findAll().getFirst();

        mockMvc.perform(get("/agendamento")
                        .param("data", horario.toLocalDate().toString())
                        .with(httpBasic(TELEFONE, SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(agendamento.getId()));

        LocalDateTime novoHorario = horario.plusHours(1);
        mockMvc.perform(put("/agendamento/{id}", agendamento.getId())
                        .with(httpBasic(TELEFONE, SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"servicoId\":%d,\"barbeiroId\":%d,\"horario\":\"%s\"}",
                                servico.getId(), barbeiro.getId(), novoHorario)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horario").value(novoHorario.toString() + ":00"));

        mockMvc.perform(patch("/agendamento/{id}/status", agendamento.getId())
                        .param("status", "EM_ATENDIMENTO")
                        .with(httpBasic(TELEFONE, SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ATENDIMENTO"));

        mockMvc.perform(patch("/agendamento/{id}/status", agendamento.getId())
                        .param("status", "FINALIZADO")
                        .with(httpBasic(TELEFONE, SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZADO"));

        mockMvc.perform(delete("/agendamento/{id}", agendamento.getId())
                        .with(httpBasic(TELEFONE, SENHA)))
                .andExpect(status().isConflict());
    }

    @Test
    void deveResponderPreflightDoFrontend() throws Exception {
        mockMvc.perform(options("/agendamento")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }
}
