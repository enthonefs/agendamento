package com.org.agendamento.infrastructure.repository;

import com.org.agendamento.infrastructure.entity.BloqueioAgenda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface BloqueioAgendaRepository extends JpaRepository<BloqueioAgenda, Long> {
    List<BloqueioAgenda> findByBarbeiroIdAndFimAfterAndInicioBefore(
            Long barbeiroId, LocalDateTime inicio, LocalDateTime fim
    );
    List<BloqueioAgenda> findByBarbeiroIdOrderByInicioAsc(Long barbeiroId);
}
