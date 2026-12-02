package ru.mirea.pethotel.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.mirea.pethotel.backend.dto.CreatePetRequest;
import ru.mirea.pethotel.backend.dto.PetResponse;
import ru.mirea.pethotel.backend.dto.UpdatePetRequest;
import ru.mirea.pethotel.backend.service.PetService;

import java.util.List;

@RestController
@RequestMapping("/api/pets")
class PetController {
    private final PetService petService;

    PetController(PetService petService) {
        this.petService = petService;
    }

    @GetMapping
    public List<PetResponse> getAllPets(@RequestParam(name = "ownerId", required = false) Long ownerId) {
        if (ownerId == null) {
            return petService.getAll().stream().map(PetResponse::from).toList();
        }
        else {
            return petService.getByOwnerId(ownerId).stream().map(PetResponse::from).toList();
        }
    }

    @GetMapping("/{id}")
    public PetResponse getPetById(@PathVariable Long id) {
        return PetResponse.from(petService.getById(id));
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public PetResponse createPet(@Valid @RequestBody CreatePetRequest request){
        return PetResponse.from(petService.create(request.ownerId(), request.name(), request.species(), request.size()));
    }

    @PutMapping(value = "/{id}")
    public PetResponse updatePetById(@PathVariable Long id, @Valid @RequestBody UpdatePetRequest request){
        return PetResponse.from(petService.update(id, request.ownerId(), request.name(), request.species(), request.size()));
    }
}
