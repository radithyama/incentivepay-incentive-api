package com.incentivepay.api.web;

import com.incentivepay.api.domain.Participant;
import com.incentivepay.api.repository.ParticipantRepository;
import com.incentivepay.api.web.dto.CreateParticipantRequest;
import com.incentivepay.api.web.dto.ParticipantResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/v1/participants")
public class ParticipantController {

    private final ParticipantRepository participantRepository;

    public ParticipantController(ParticipantRepository participantRepository) {
        this.participantRepository = participantRepository;
    }

    @GetMapping
    public List<ParticipantResponse> list() {
        return participantRepository.findAll().stream().map(ParticipantResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ParticipantResponse create(@Valid @RequestBody CreateParticipantRequest request) {
        Participant participant = new Participant(request.externalRef(), request.displayName(), request.email(), request.type());
        return ParticipantResponse.from(participantRepository.save(participant));
    }
}
