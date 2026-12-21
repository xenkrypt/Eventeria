package com.eventeria.events.controller;

import com.eventeria.events.dto.PosterUploadResponse;
import com.eventeria.events.service.PosterStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
public class PosterUploadController {

    private final PosterStorageService storage;

    @PostMapping("/posters")
    @ResponseStatus(HttpStatus.CREATED)
    public PosterUploadResponse uploadPoster(@RequestParam("file") MultipartFile file) {
        return new PosterUploadResponse(storage.store(file));
    }
}
