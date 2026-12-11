package com.studytracker.controller;

import com.studytracker.dto.request.ReactionRequestDTO;
import com.studytracker.dto.response.ProfileDTO;
import com.studytracker.dto.response.ReactionsDTO;
import com.studytracker.service.ProfileService;
import com.studytracker.service.ReactionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ranking")
@Tag(name = "Ranking")
public class SocialController {

    private final ReactionService reactionService;
    private final ProfileService profileService;

    public SocialController(ReactionService reactionService, ProfileService profileService) {
        this.reactionService = reactionService;
        this.profileService = profileService;
    }

    @GetMapping("/reactions")
    public ReactionsDTO reactions() {
        return reactionService.getWeek();
    }

    /** Da a reacao, ou tira se ja tinha dado hoje. */
    @PostMapping("/reactions")
    public ReactionsDTO react(@Valid @RequestBody ReactionRequestDTO request) {
        return reactionService.toggle(request);
    }

    @GetMapping("/users/{userId}/profile")
    public ProfileDTO profile(@PathVariable Long userId) {
        return profileService.get(userId);
    }
}
