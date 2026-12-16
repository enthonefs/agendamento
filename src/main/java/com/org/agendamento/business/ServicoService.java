package com.org.agendamento.business;

import com.org.agendamento.business.dto.ServicoRequest;
import com.org.agendamento.infrastructure.entity.Servico;
import com.org.agendamento.infrastructure.repository.ServicoRepository;
import com.org.agendamento.infrastructure.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ServicoService {

    private final ServicoRepository servicoRepository;

    public Page<Servico> buscarTodos(Pageable pageable){
        return servicoRepository.findAll(pageable);
    }

    public List<Servico> buscarAtivos() {
        return servicoRepository.findAll().stream().filter(Servico::estaAtivo).toList();
    }

    public Servico criarServico(ServicoRequest request){
        Servico servico = Servico.builder()
                .servico(request.servico())
                .valor(request.valor())
                .duracaoMinutos(request.duracaoMinutos())
                .ativo(request.ativo() == null || request.ativo())
                .build();
        return servicoRepository.save(servico);
    }


    public Servico atualizarServico(Long id, ServicoRequest request){
        Servico servicoAtual = servicoRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Serviço não encontrado."));

        servicoAtual.setServico(request.servico());
        servicoAtual.setValor(request.valor());
        if (request.duracaoMinutos() != null) {
            servicoAtual.setDuracaoMinutos(request.duracaoMinutos());
        }
        if (request.ativo() != null) {
            servicoAtual.setAtivo(request.ativo());
        }

        return servicoRepository.saveAndFlush(servicoAtual);

    }

    public void apagarServico(Long id){
        if (!servicoRepository.existsById(id)) {
            throw new ResourceNotFoundException("Serviço não encontrado.");
        }
        servicoRepository.deleteById(id);
    }
}
