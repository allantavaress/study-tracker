package com.studytracker.service;

import com.studytracker.dto.request.MockExamRequestDTO;
import com.studytracker.dto.response.MockExamDTO;
import com.studytracker.entity.MockExam;
import com.studytracker.exception.BusinessException;
import com.studytracker.exception.ResourceNotFoundException;
import com.studytracker.repository.MockExamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Simulados do usuario (nota e tempo), do mais antigo ao mais novo para o grafico de evolucao. */
@Service
public class MockExamService {

    private final MockExamRepository repository;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public MockExamService(MockExamRepository repository, CurrentUserProvider currentUser, Clock clock) {
        this.repository = repository;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<MockExamDTO> list() {
        return repository.findByUserIdOrderByExamDateAscIdAsc(currentUser.getUserId()).stream()
                .map(MockExamDTO::from).toList();
    }

    @Transactional
    public MockExamDTO create(MockExamRequestDTO dto) {
        MockExam exam = new MockExam();
        exam.setUserId(currentUser.getUserId());
        exam.setCreatedAt(LocalDateTime.now(clock));
        apply(exam, dto);
        return MockExamDTO.from(repository.save(exam));
    }

    @Transactional
    public MockExamDTO update(Long id, MockExamRequestDTO dto) {
        MockExam exam = findOwned(id);
        apply(exam, dto);
        return MockExamDTO.from(repository.save(exam));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(findOwned(id));
    }

    private MockExam findOwned(Long id) {
        return repository.findByIdAndUserId(id, currentUser.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Simulado não encontrado"));
    }

    private void apply(MockExam exam, MockExamRequestDTO dto) {
        if (dto.correctAnswers() > dto.totalQuestions()) {
            throw new BusinessException("Os acertos não podem passar do total de questões");
        }
        if (dto.examDate().isAfter(LocalDate.now(clock))) {
            throw new BusinessException("A data do simulado não pode estar no futuro");
        }
        exam.setTitle(dto.title().trim());
        exam.setExamDate(dto.examDate());
        exam.setTotalQuestions(dto.totalQuestions());
        exam.setCorrectAnswers(dto.correctAnswers());
        exam.setDurationMinutes(dto.durationMinutes());
        exam.setNotes(dto.notes() == null || dto.notes().isBlank() ? null : dto.notes().trim());
    }
}
