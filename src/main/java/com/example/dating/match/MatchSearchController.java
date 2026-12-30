package com.example.dating.match;

import com.example.dating.common.PageResponse;
import com.example.dating.match.dto.MatchCandidateResponse;
import com.example.dating.match.dto.MatchSearchRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches")
@Validated
public class MatchSearchController {

    private final MatchSearchService matchSearchService;

    public MatchSearchController(MatchSearchService matchSearchService) {
        this.matchSearchService = matchSearchService;
    }

    @GetMapping("/search")
    public PageResponse<MatchCandidateResponse> search(Authentication authentication,
                                                       @Valid @ModelAttribute MatchSearchRequest request) {
        return matchSearchService.search(authentication.getName(), request);
    }
}
