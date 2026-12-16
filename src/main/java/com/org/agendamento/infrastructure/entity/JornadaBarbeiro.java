package com.org.agendamento.infrastructure.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "jornada_barbeiro")
public class JornadaBarbeiro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barbeiro_id", nullable = false)
    private Barbeiro barbeiro;

    @Enumerated(EnumType.STRING)
    @Column(name = "dia_semana", length = 20, nullable = false)
    private DayOfWeek diaSemana;

    @Column(name = "inicio", nullable = false)
    private LocalTime inicio;

    @Column(name = "fim", nullable = false)
    private LocalTime fim;
}
