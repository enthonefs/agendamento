package com.org.agendamento.controller;

import com.org.agendamento.infrastructure.entity.Agendamento;
import com.org.agendamento.infrastructure.entity.Barbeiro;
import com.org.agendamento.infrastructure.entity.Cliente;
import com.org.agendamento.infrastructure.entity.Servico;
import com.org.agendamento.infrastructure.entity.PerfilUsuario;
import com.org.agendamento.infrastructure.entity.JornadaBarbeiro;
import com.org.agendamento.infrastructure.repository.AgendamentoRepository;
import com.org.agendamento.infrastructure.repository.BarbeiroRepository;
import com.org.agendamento.infrastructure.repository.ClienteRepository;
import com.org.agendamento.infrastructure.repository.ServicoRepository;
import com.org.agendamento.infrastructure.repository.JornadaBarbeiroRepository;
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
import java.time.LocalDate;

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
    @Autowired private JornadaBarbeiroRepository jornadaRepository;

    private Cliente cliente;
    private Barbeiro barbeiro;
    private Servico servico;

    @BeforeEach
    void prepararDados() {
        agendamentoRepository.deleteAll();
        jornadaRepository.deleteAll();
        clienteRepository.deleteAll();
        barbeiroRepository.deleteAll();
        servicoRepository.deleteAll();

        cliente = clienteRepository.save(Cliente.builder()
                .nome("Cliente Teste")
                .telefone(TELEFONE)
                .senha(passwordEncoder.encode(SENHA))
                .perfil(PerfilUsuario.ADMIN)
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
    void cadastroPublicoDeveCriarClienteSemAcessoAdministrativo() throws Exception {
        mockMvc.perform(post("/cliente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Cliente Portal","telefone":"81988888888","senha":"senha-nova"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/cliente").with(httpBasic("81988888888", "senha-nova")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/agendamento").param("data", "2099-01-01")
                        .with(httpBasic("81988888888", "senha-nova")))
                .andExpect(status().isForbidden());
    }

    @Test
    void clienteDeveAgendarSemInformarClienteIdEConsultarSomenteOsPropriosAgendamentos() throws Exception {
        Cliente clientePortal = clienteRepository.save(Cliente.builder()
                .nome("Cliente Portal")
                .telefone("81988888888")
                .senha(passwordEncoder.encode("senha-nova"))
                .perfil(PerfilUsuario.CLIENTE)
                .build());

        LocalDate dataAgendamento = LocalDate.of(2099, 1, 1);
        jornadaRepository.save(JornadaBarbeiro.builder()
                .barbeiro(barbeiro)
                .diaSemana(dataAgendamento.getDayOfWeek())
                .inicio(java.time.LocalTime.of(9, 0))
                .fim(java.time.LocalTime.of(12, 0))
                .build());
        String horario = dataAgendamento.atTime(9, 0).toString();
        String payloadLegado = String.format(
                "{\"clienteId\":%d,\"servicoId\":%d,\"barbeiroId\":%d,\"horario\":\"%s\"}",
                cliente.getId(), servico.getId(), barbeiro.getId(), horario);

        mockMvc.perform(post("/agendamento")
                        .with(httpBasic("81988888888", "senha-nova"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadLegado))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/agendamento/meu")
                        .with(httpBasic("81988888888", "senha-nova"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"clienteId":%d,"servicoId":%d,"barbeiroId":%d,"horario":"%s"}
                                """, cliente.getId(), servico.getId(), barbeiro.getId(), horario)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cliente.id").value(clientePortal.getId()));

        Agendamento agendamentoDoPortal = agendamentoRepository.findAll().getFirst();
        clienteRepository.save(Cliente.builder()
                .nome("Outro Cliente")
                .telefone("81977777777")
                .senha(passwordEncoder.encode("outra-senha"))
                .perfil(PerfilUsuario.CLIENTE)
                .build());

        mockMvc.perform(delete("/agendamento/{id}", agendamentoDoPortal.getId())
                        .with(httpBasic("81977777777", "outra-senha")))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/agendamento/meus").with(httpBasic("81977777777", "outra-senha")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(get("/agendamento/meus").with(httpBasic("81988888888", "senha-nova")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cliente.id").value(clientePortal.getId()));
    }

    @Test
    void deveResponderPreflightDoFrontend() throws Exception {
        mockMvc.perform(options("/agendamento")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void clienteNaoDeveAcessarCatalogoAdministrativoCompleto() throws Exception {
        Cliente clientePortal = clienteRepository.save(Cliente.builder()
                .nome("Cliente Catalogo")
                .telefone("81988888888")
                .senha(passwordEncoder.encode("senha-nova"))
                .perfil(PerfilUsuario.CLIENTE)
                .build());

        mockMvc.perform(get("/servico").with(httpBasic(clientePortal.getTelefone(), "senha-nova")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/servico/ativos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ativo").value(true));
    }

    @Test
    void deveConsultarDisponibilidadePublicaEProtegerConfiguracaoDaJornada() throws Exception {
        String data = "2099-01-01";
        clienteRepository.save(Cliente.builder()
                .nome("Cliente Jornada")
                .telefone("81988888888")
                .senha(passwordEncoder.encode("senha-nova"))
                .perfil(PerfilUsuario.CLIENTE)
                .build());
        mockMvc.perform(post("/barbeiro/{id}/jornada", barbeiro.getId())
                        .with(httpBasic(TELEFONE, SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"diaSemana":"%s","inicio":"09:00","fim":"10:00"}
                                """, LocalDate.parse(data).getDayOfWeek())))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/disponibilidade")
                        .param("servicoId", servico.getId().toString())
                        .param("barbeiroId", barbeiro.getId().toString())
                        .param("data", data))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].horario").value(data + "T09:00:00"));

        mockMvc.perform(post("/barbeiro/{id}/jornada", barbeiro.getId())
                        .with(httpBasic("81988888888", "senha-nova"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"diaSemana":"%s","inicio":"10:00","fim":"11:00"}
                                """, LocalDate.parse(data).getDayOfWeek())))
                .andExpect(status().isForbidden());
    }
}
