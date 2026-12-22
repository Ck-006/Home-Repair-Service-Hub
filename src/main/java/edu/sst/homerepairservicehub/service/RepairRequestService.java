package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class RepairRequestService {

    private final RepairRequestRepository repairRequestRepository;
    private final CustomerProfileRepository customerProfileRepository;

    public RepairRequestService(
            RepairRequestRepository repairRequestRepository,
            CustomerProfileRepository customerProfileRepository
    ) {
        this.repairRequestRepository = repairRequestRepository;
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        String title = InputNormalizer.requireNonBlank(request.title(), "title");
        String description = InputNormalizer.requireNonBlank(request.description(), "description");
        var tags = InputNormalizer.normalizeTags(request.tags());
        CustomerProfile owner = getOwnerOrThrow(request.ownerId());

        RepairRequest repairRequest = new RepairRequest(title, description, tags, owner);
        return toResponse(repairRequestRepository.saveAndFlush(repairRequest));
    }

    public List<RepairRequestResponse> findAll() {
        return repairRequestRepository.findAll().stream()
                .sorted(Comparator.comparing(RepairRequest::getId))
                .map(this::toResponse)
                .toList();
    }

    public RepairRequestResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest repairRequest = getOrThrow(id);

        String title = InputNormalizer.requireNonBlank(request.title(), "title");
        String description = InputNormalizer.requireNonBlank(request.description(), "description");
        var tags = InputNormalizer.normalizeTags(request.tags());
        CustomerProfile owner = getOwnerOrThrow(request.ownerId());

        repairRequest.setTitle(title);
        repairRequest.setDescription(description);
        repairRequest.setTags(tags);
        repairRequest.setOwner(owner);

        return toResponse(repairRequestRepository.saveAndFlush(repairRequest));
    }

    /**
     * Applies partial updates; omitted fields and explicit {@code null} values keep their existing values.
     */
    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest repairRequest = getOrThrow(id);

        if (request.title() != null) {
            repairRequest.setTitle(InputNormalizer.requireNonBlank(request.title(), "title"));
        }
        if (request.description() != null) {
            repairRequest.setDescription(InputNormalizer.requireNonBlank(request.description(), "description"));
        }
        if (request.tags() != null) {
            repairRequest.setTags(InputNormalizer.normalizeTags(request.tags()));
        }
        if (request.ownerId() != null) {
            repairRequest.setOwner(getOwnerOrThrow(request.ownerId()));
        }

        return toResponse(repairRequestRepository.saveAndFlush(repairRequest));
    }

    public List<RepairRequestResponse> searchByTag(String tag) {
        String normalizedTag = InputNormalizer.requireNonBlank(tag, "tag");
        return repairRequestRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        if (!customerProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer profile not found: " + ownerId
            );
        }
        return repairRequestRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private RepairRequest getOrThrow(Long id) {
        return repairRequestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Repair request not found: " + id
                ));
    }

    private CustomerProfile getOwnerOrThrow(Long ownerId) {
        if (ownerId == null || ownerId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId must be a positive ID");
        }
        return customerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found: " + ownerId
                ));
    }

    private RepairRequestResponse toResponse(RepairRequest repairRequest) {
        return new RepairRequestResponse(
                repairRequest.getId(),
                repairRequest.getTitle(),
                repairRequest.getDescription(),
                repairRequest.getTags().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList(),
                repairRequest.getOwner().getId(),
                repairRequest.getOwner().getName(),
                repairRequest.getCreatedAt(),
                repairRequest.getUpdatedAt()
        );
    }
}
