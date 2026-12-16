package com.org.agendamento.business;

import com.org.agendamento.business.dto.BloqueioAgendaRequest;
import com.org.agendamento.business.dto.JornadaRequest;
import com.org.agendamento.infrastructure.entity.Barbeiro;
import com.org.agendamento.infrastructure.entity.BloqueioAgenda;
import com.org.agendamento.infrastructure.entity.JornadaBarbeiro;
import com.org.agendamento.infrastructure.exceptions.ConflictException;
import com.org.agendamento.infrastructure.exceptions.ResourceNotFoundException;
import com.org.agendamento.infrastructure.repository.BarbeiroRepository;
import com.org.agendamento.infrastructure.repository.BloqueioAgendaRepository;
import com.org.agendamento.infrastructure.repository.JornadaBarbeiroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BarbeiroAgendaService {

    private final BarbeiroRepository barbeiroRepository;
    private final JornadaBarbeiroRepository jornadaRepository;
    private final BloqueioAgendaRepository bloqueioRepository;

    @Transactional(readOnly = true)
    public List<JornadaBarbeiro> listarJornadas(Long barbeiroId) {
        validarBarbeiro(barbeiroId);
        return jornadaRepository.findByBarbeiroIdOrderByDiaSemanaAscInicioAsc(barbeiroId);
    }

    @Transactional
    public JornadaBarbeiro adicionarJornada(Long barbeiroId, JornadaRequest request) {
        Barbeiro barbeiro = validarBarbeiro(barbeiroId);
        validarIntervalo(request.inicio(), request.fim());
        return jornadaRepository.save(JornadaBarbeiro.builder()
                .barbeiro(barbeiro)
                .diaSemana(request.diaSemana())
                .inicio(request.inicio())
                .fim(request.fim())
                .build());
    }

    @Transactional
    public void removerJornada(Long barbeiroId, Long jornadaId) {
        validarBarbeiro(barbeiroId);
        JornadaBarbeiro jornada = jornadaRepository.findById(jornadaId).orElseThrow(
                () -> new ResourceNotFoundException("Jornada não encontrada."));
        if (!jornada.getBarbeiro().getId().equals(barbeiroId)) {
            throw new ResourceNotFoundException("Jornada não encontrada.");
        }
        jornadaRepository.delete(jornada);
    }

    @Transactional(readOnly = true)
    public List<BloqueioAgenda> listarBloqueios(Long barbeiroId) {
        validarBarbeiro(barbeiroId);
        return bloqueioRepository.findByBarbeiroIdOrderByInicioAsc(barbeiroId);
    }

    @Transactional
    public BloqueioAgenda adicionarBloqueio(Long barbeiroId, BloqueioAgendaRequest request) {
        Barbeiro barbeiro = validarBarbeiro(barbeiroId);
        validarIntervalo(request.inicio(), request.fim());
        return bloqueioRepository.save(BloqueioAgenda.builder()
                .barbeiro(barbeiro)
                .inicio(request.inicio())
                .fim(request.fim())
                .motivo(request.motivo())
                .build());
    }

    @Transactional
    public void removerBloqueio(Long barbeiroId, Long bloqueioId) {
        validarBarbeiro(barbeiroId);
        BloqueioAgenda bloqueio = bloqueioRepository.findById(bloqueioId).orElseThrow(
                () -> new ResourceNotFoundException("Bloqueio não encontrado."));
        if (!bloqueio.getBarbeiro().getId().equals(barbeiroId)) {
            throw new ResourceNotFoundException("Bloqueio não encontrado.");
        }
        bloqueioRepository.delete(bloqueio);
    }

    private Barbeiro validarBarbeiro(Long barbeiroId) {
        return barbeiroRepository.findById(barbeiroId).orElseThrow(
                () -> new ResourceNotFoundException("Barbeiro não encontrado."));
    }

    private void validarIntervalo(java.time.LocalTime inicio, java.time.LocalTime fim) {
        if (!inicio.isBefore(fim)) {
            throw new ConflictException("O início deve ser anterior ao fim.");
        }
    }

    private void validarIntervalo(LocalDateTime inicio, LocalDateTime fim) {
        if (!inicio.isBefore(fim)) {
            throw new ConflictException("O início deve ser anterior ao fim.");
        }
    }
}
