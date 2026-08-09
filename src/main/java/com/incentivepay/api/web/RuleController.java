package com.incentivepay.api.web;

import com.incentivepay.api.repository.IncentiveRuleRepository;
import com.incentivepay.api.service.RuleService;
import com.incentivepay.api.web.dto.CreateRuleRequest;
import com.incentivepay.api.web.dto.RuleResponse;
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
@RequestMapping("/v1/rules")
public class RuleController {

    private final RuleService ruleService;
    private final IncentiveRuleRepository ruleRepository;

    public RuleController(RuleService ruleService, IncentiveRuleRepository ruleRepository) {
        this.ruleService = ruleService;
        this.ruleRepository = ruleRepository;
    }

    @GetMapping
    public List<RuleResponse> list() {
        return ruleRepository.findAll().stream().map(RuleResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RuleResponse create(@Valid @RequestBody CreateRuleRequest request) {
        return RuleResponse.from(ruleService.create(request));
    }
}
