package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class CustomerProfileService {

    private final CustomerProfileRepository customerProfileRepository;

    public CustomerProfileService(CustomerProfileRepository customerProfileRepository) {
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        String name = InputNormalizer.requireNonBlank(request.name(), "name");
        String email = InputNormalizer.requireNonBlank(request.email(), "email");
        String description = InputNormalizer.requireNonBlank(request.description(), "description");
        var tags = InputNormalizer.normalizeTags(request.tags());

        ensureEmailAvailable(email, null);

        CustomerProfile profile = new CustomerProfile(name, email, description, tags);
        return toResponse(saveAndHandleConflict(profile, email));
    }

    public List<CustomerProfileResponse> findAll() {
        return customerProfileRepository.findAll().stream()
                .sorted(Comparator.comparing(CustomerProfile::getId))
                .map(this::toResponse)
                .toList();
    }

    public CustomerProfileResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        CustomerProfile profile = getOrThrow(id);

        String name = InputNormalizer.requireNonBlank(request.name(), "name");
        String email = InputNormalizer.requireNonBlank(request.email(), "email");
        String description = InputNormalizer.requireNonBlank(request.description(), "description");
        var tags = InputNormalizer.normalizeTags(request.tags());

        ensureEmailAvailable(email, id);

        profile.setName(name);
        profile.setEmail(email);
        profile.setDescription(description);
        profile.setTags(tags);

        return toResponse(saveAndHandleConflict(profile, email));
    }

    /**
     * Applies partial updates; omitted fields and explicit {@code null} values keep their existing values.
     */
    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        CustomerProfile profile = getOrThrow(id);
        String candidateEmail = profile.getEmail();

        if (request.name() != null) {
            profile.setName(InputNormalizer.requireNonBlank(request.name(), "name"));
        }
        if (request.email() != null) {
            String email = InputNormalizer.requireNonBlank(request.email(), "email");
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
            candidateEmail = email;
        }
        if (request.description() != null) {
            profile.setDescription(InputNormalizer.requireNonBlank(request.description(), "description"));
        }
        if (request.tags() != null) {
            profile.setTags(InputNormalizer.normalizeTags(request.tags()));
        }

        return toResponse(saveAndHandleConflict(profile, candidateEmail));
    }

    public List<CustomerProfileResponse> searchByTag(String tag) {
        String normalizedTag = InputNormalizer.requireNonBlank(tag, "tag");
        return customerProfileRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    private CustomerProfile getOrThrow(Long id) {
        return customerProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found: " + id
                ));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        customerProfileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (currentProfileId == null || !existing.getId().equals(currentProfileId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A customer profile with contact email already exists: " + email
                );
            }
        });
    }

    private CustomerProfile saveAndHandleConflict(CustomerProfile profile, String email) {
        try {
            return customerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A customer profile with contact email already exists: " + email,
                    ex
            );
        }
    }

    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                profile.getTags().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
