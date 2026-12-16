package com.org.agendamento.business;

import com.org.agendamento.business.dto.HorarioDisponivelResponse;
import com.org.agendamento.infrastructure.entity.Agendamento;
import com.org.agendamento.infrastructure.entity.Barbeiro;
import com.org.agendamento.infrastructure.entity.JornadaBarbeiro;
import com.org.agendamento.infrastructure.entity.Servico;
import com.org.agendamento.infrastructure.entity.StatusAtendimento;
import com.org.agendamento.infrastructure.exceptions.ConflictException;
import com.org.agendamento.infrastructure.exceptions.ResourceNotFoundException;
import com.org.agendamento.infrastructure.repository.AgendamentoRepository;
import com.org.agendamento.infrastructure.repository.BarbeiroRepository;
import com.org.agendamento.infrastructure.repository.BloqueioAgendaRepository;
import com.org.agendamento.infrastructure.repository.JornadaBarbeiroRepository;
import com.org.agendamento.infrastructure.repository.ServicoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DisponibilidadeService {

    private static final int INTERVALO_SLOTS_MINUTOS = 30;

    private final ServicoRepository servicoRepository;
    private final BarbeiroRepository barbeiroRepository;
    private final JornadaBarbeiroRepository jornadaRepository;
    private final BloqueioAgendaRepository bloqueioRepository;
    private final AgendamentoRepository agendamentoRepository;

    @Transactional(readOnly = true)
    public List<HorarioDisponivelResponse> consultar(Long servicoId, Long barbeiroId, LocalDate data) {
        Servico servico = buscarServicoAtivo(servicoId);
        List<Barbeiro> barbeiros = barbeiroId == null
                ? barbeiroRepository.findByAtivoTrueOrderByNomeAsc()
                : List.of(buscarBarbeiroAtivo(barbeiroId));

        List<HorarioDisponivelResponse> horarios = new ArrayList<>();
        barbeiros.forEach(barbeiro -> gerarHorarios(barbeiro, servico, data).forEach(horario ->
                horarios.add(new HorarioDisponivelResponse(horario,
                        com.org.agendamento.business.dto.BarbeiroResponse.from(barbeiro)))));
        return horarios.stream()
                .sorted(Comparator.comparing(HorarioDisponivelResponse::horario)
                        .thenComparing(response -> response.barbeiro().nome()))
                .toList();
    }

    public void validarHorarioDisponivel(Barbeiro barbeiro, Servico servico,
                                         LocalDateTime inicio, Long agendamentoIgnorado,
                                         boolean exigirJornada) {
        LocalDateTime fim = inicio.plusMinutes(servico.duracaoEfetivaEmMinutos());
        List<JornadaBarbeiro> jornadas = jornadaRepository.findByBarbeiroIdAndDiaSemanaOrderByInicioAsc(
                barbeiro.getId(), inicio.toLocalDate().getDayOfWeek());

        if (jornadas.isEmpty() && exigirJornada) {
            throw new ConflictException("Barbeiro ainda não possui jornada configurada.");
        }
        if (!jornadas.isEmpty() && jornadas.stream().noneMatch(jornada ->
                !inicio.toLocalTime().isBefore(jornada.getInicio())
                        && !fim.toLocalTime().isAfter(jornada.getFim()))) {
            throw new ConflictException("Horário fora da jornada do barbeiro.");
        }

        if (possuiBloqueio(barbeiro.getId(), inicio, fim)) {
            throw new ConflictException("Horário bloqueado para o barbeiro.");
        }

        if (possuiAgendamentoSobreposto(barbeiro.getId(), inicio, fim, agendamentoIgnorado)) {
            throw new ConflictException("Horário não disponível.");
        }
    }

    private List<LocalDateTime> gerarHorarios(Barbeiro barbeiro, Servico servico, LocalDate data) {
        List<JornadaBarbeiro> jornadas = jornadaRepository.findByBarbeiroIdAndDiaSemanaOrderByInicioAsc(
                barbeiro.getId(), data.getDayOfWeek());
        List<LocalDateTime> horarios = new ArrayList<>();

        for (JornadaBarbeiro jornada : jornadas) {
            LocalDateTime inicio = LocalDateTime.of(data, jornada.getInicio());
            LocalDateTime limite = LocalDateTime.of(data, jornada.getFim());
            while (!inicio.plusMinutes(servico.duracaoEfetivaEmMinutos()).isAfter(limite)) {
                LocalDateTime fim = inicio.plusMinutes(servico.duracaoEfetivaEmMinutos());
                if (inicio.isAfter(LocalDateTime.now())
                        && !possuiBloqueio(barbeiro.getId(), inicio, fim)
                        && !possuiAgendamentoSobreposto(barbeiro.getId(), inicio, fim, null)) {
                    horarios.add(inicio);
                }
                inicio = inicio.plusMinutes(INTERVALO_SLOTS_MINUTOS);
            }
        }
        return horarios;
    }

    private boolean possuiAgendamentoSobreposto(Long barbeiroId, LocalDateTime inicio,
                                                 LocalDateTime fim, Long agendamentoIgnorado) {
        return agendamentoRepository.findByBarbeiroId(barbeiroId).stream()
                .filter(agendamento -> agendamento.getStatus() != StatusAtendimento.CANCELADO)
                .filter(agendamento -> agendamentoIgnorado == null
                        || !agendamento.getId().equals(agendamentoIgnorado))
                .anyMatch(agendamento -> {
                    LocalDateTime agendamentoFim = agendamento.getHorario()
                            .plusMinutes(agendamento.getServico().duracaoEfetivaEmMinutos());
                    return agendamento.getHorario().isBefore(fim) && agendamentoFim.isAfter(inicio);
                });
    }

    private boolean possuiBloqueio(Long barbeiroId, LocalDateTime inicio, LocalDateTime fim) {
        return !bloqueioRepository.findByBarbeiroIdAndFimAfterAndInicioBefore(barbeiroId, inicio, fim).isEmpty();
    }

    private Servico buscarServicoAtivo(Long servicoId) {
        Servico servico = servicoRepository.findById(servicoId).orElseThrow(
                () -> new ResourceNotFoundException("Serviço indisponível."));
        if (!servico.estaAtivo()) {
            throw new ConflictException("Serviço indisponível.");
        }
        return servico;
    }

    private Barbeiro buscarBarbeiroAtivo(Long barbeiroId) {
        Barbeiro barbeiro = barbeiroRepository.findById(barbeiroId).orElseThrow(
                () -> new ResourceNotFoundException("Barbeiro não encontrado."));
        if (!barbeiro.isAtivo()) {
            throw new ConflictException("Barbeiro não está disponível para agendamentos.");
        }
        return barbeiro;
    }
}
