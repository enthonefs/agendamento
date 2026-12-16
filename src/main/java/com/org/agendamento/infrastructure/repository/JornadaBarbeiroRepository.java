package com.org.agendamento.infrastructure.repository;

import com.org.agendamento.infrastructure.entity.JornadaBarbeiro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;

public interface JornadaBarbeiroRepository extends JpaRepository<JornadaBarbeiro, Long> {
    List<JornadaBarbeiro> findByBarbeiroIdOrderByDiaSemanaAscInicioAsc(Long barbeiroId);
    List<JornadaBarbeiro> findByBarbeiroIdAndDiaSemanaOrderByInicioAsc(Long barbeiroId, DayOfWeek diaSemana);
}
