package com.bugbust.service;

import com.bugbust.dto.TagDTO;
import com.bugbust.entity.Tag;
import com.bugbust.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TagService {

    private final TagRepository tagRepository;

    public List<TagDTO> getAllTags() {
        return tagRepository.findAll()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public List<TagDTO> getPopularTags() {
        return tagRepository.findTop10ByOrderByUseCountDesc()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public TagDTO getTagByName(String name) {
        Tag tag = tagRepository.findByName(name)
                .orElseThrow(() -> new RuntimeException("Tag not found"));
        return mapToDTO(tag);
    }

    private TagDTO mapToDTO(Tag tag) {
        return TagDTO.builder()
                .id(tag.getId())
                .name(tag.getName())
                .description(tag.getDescription())
                .useCount(tag.getUseCount())
                .build();
    }
}