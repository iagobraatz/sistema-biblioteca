package com.biblioteca.service;

import com.biblioteca.dto.DashboardResumo;
import com.biblioteca.model.StatusEmprestimo;
import com.biblioteca.repository.EmprestimoRepository;
import com.biblioteca.repository.LeitorRepository;
import com.biblioteca.repository.LivroRepository;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final LivroRepository livroRepository;
    private final LeitorRepository leitorRepository;
    private final EmprestimoRepository emprestimoRepository;
    private final Clock clock;

    public DashboardService(LivroRepository livroRepository, LeitorRepository leitorRepository,
                            EmprestimoRepository emprestimoRepository, Clock clock) {
        this.livroRepository = livroRepository;
        this.leitorRepository = leitorRepository;
        this.emprestimoRepository = emprestimoRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardResumo resumo() {
        LocalDate hoje = LocalDate.now(clock);
        return new DashboardResumo(
                livroRepository.count(),
                livroRepository.somarExemplaresDisponiveis(),
                leitorRepository.count(),
                emprestimoRepository.countByStatus(StatusEmprestimo.ATIVO),
                emprestimoRepository.countByStatusAndDataPrevistaDevolucaoBefore(StatusEmprestimo.ATIVO, hoje));
    }
}
