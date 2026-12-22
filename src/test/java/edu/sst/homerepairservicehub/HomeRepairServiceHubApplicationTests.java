package edu.sst.homerepairservicehub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class HomeRepairServiceHubApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerProfileRepository customerProfileRepository;

    @Autowired
    private RepairRequestRepository repairRequestRepository;

    @BeforeEach
    void setUp() {
        repairRequestRepository.deleteAll();
        customerProfileRepository.deleteAll();
    }

    @Test
    void walkthroughSampleCreateSearchAndLookupByOwner() throws Exception {
        long profileId = createProfile(
                "Sam Patel",
                "sam@example.test",
                "Customer in North District",
                "[\"north-district\"]"
        );

        long listingId = createListing(
                "Leaking kitchen tap",
                "Kitchen tap leaks at the base",
                "[\"plumbing\"]",
                profileId
        );

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(profileId))
                .andExpect(jsonPath("$[0].name").value("Sam Patel"))
                .andExpect(jsonPath("$[0].email").value("sam@example.test"))
                .andExpect(jsonPath("$[0].description").value("Customer in North District"))
                .andExpect(jsonPath("$[0].tags", contains("north-district")))
                .andExpect(jsonPath("$[0].createdAt", notNullValue()))
                .andExpect(jsonPath("$[0].updatedAt", notNullValue()));

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.listings").doesNotExist());

        mockMvc.perform(get("/api/profiles/search").param("tag", "NoRtH-DiStRiCt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(profileId));

        mockMvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId))
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
                .andExpect(jsonPath("$.tags", contains("plumbing")))
                .andExpect(jsonPath("$.ownerId").value(profileId))
                .andExpect(jsonPath("$.ownerName").value("Sam Patel"))
                .andExpect(jsonPath("$.owner").doesNotExist());

        mockMvc.perform(get("/api/listings/search").param("tag", "PLUMBING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(listingId));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(listingId))
                .andExpect(jsonPath("$[0].title").value("Leaking kitchen tap"));
    }

    @Test
    void profilePutReplacesFullStateAndAllowsKeepingOwnEmail() throws Exception {
        long profileId = createProfile(
                "Sam Patel",
                "sam@example.test",
                "Customer in North District",
                "[\"north-district\"]"
        );

        String replacePayload = """
                {
                  "name": "Sam R. Patel",
                  "email": "SAM@example.test",
                  "description": "Homeowner in West District",
                  "tags": ["west-district", "WEST-DISTRICT", "weekend-only"]
                }
                """;

        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replacePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.name").value("Sam R. Patel"))
                .andExpect(jsonPath("$.email").value("SAM@example.test"))
                .andExpect(jsonPath("$.description").value("Homeowner in West District"))
                .andExpect(jsonPath("$.tags", contains("weekend-only", "west-district")));

        mockMvc.perform(get("/api/profiles/search").param("tag", "north-district"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void profilePatchUpdatesSuppliedFieldsAndIgnoresExplicitNull() throws Exception {
        long profileId = createProfile(
                "Sam Patel",
                "sam@example.test",
                "Customer in North District",
                "[\"north-district\", \"evenings\"]"
        );

        String patchPayload = """
                {
                  "name": null,
                  "description": "Customer in Central District",
                  "tags": null
                }
                """;

        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.description").value("Customer in Central District"))
                .andExpect(jsonPath("$.tags", contains("evenings", "north-district")));
    }

    @Test
    void listingPutAndPatchPreserveIdAndIgnoreExplicitNull() throws Exception {
        long samId = createProfile(
                "Sam Patel",
                "sam@example.test",
                "Customer in North District",
                "[\"north-district\"]"
        );
        long mayaId = createProfile(
                "Maya Nair",
                "maya@example.test",
                "Customer in East District",
                "[\"east-district\"]"
        );

        long listingId = createListing(
                "Leaking kitchen tap",
                "Kitchen tap leaks at the base",
                "[\"plumbing\", \"kitchen\"]",
                samId
        );

        String patchPayload = """
                {
                  "title": null,
                  "description": "Slow drip under kitchen sink elbow",
                  "ownerId": null
                }
                """;

        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId))
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.description").value("Slow drip under kitchen sink elbow"))
                .andExpect(jsonPath("$.tags", contains("kitchen", "plumbing")))
                .andExpect(jsonPath("$.ownerId").value(samId))
                .andExpect(jsonPath("$.ownerName").value("Sam Patel"));

        String replacePayload = """
                {
                  "title": "Ceiling fan wobbling",
                  "description": "Living room fan wobbles on high speed",
                  "tags": ["electrical", "fan"],
                  "ownerId": %d
                }
                """.formatted(mayaId);

        mockMvc.perform(put("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replacePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId))
                .andExpect(jsonPath("$.title").value("Ceiling fan wobbling"))
                .andExpect(jsonPath("$.tags", contains("electrical", "fan")))
                .andExpect(jsonPath("$.ownerId").value(mayaId))
                .andExpect(jsonPath("$.ownerName").value("Maya Nair"));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", samId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", mayaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(listingId));
    }

    @Test
    void duplicateEmailConflictsCaseInsensitivelyOnCreatePutAndPatch() throws Exception {
        createProfile("Sam Patel", "sam@example.test", "North District", "[\"north-district\"]");
        long mayaId = createProfile("Maya Nair", "maya@example.test", "East District", "[\"east-district\"]");

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate Sam",
                                  "email": "SAM@EXAMPLE.TEST",
                                  "description": "Duplicate email check",
                                  "tags": ["north-district"]
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/profiles/{id}", mayaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Maya Nair",
                                  "email": "Sam@Example.test",
                                  "description": "East District",
                                  "tags": ["east-district"]
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/profiles/{id}", mayaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "SAM@example.test"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void missingRecordsAndUnknownOwnersReturn404() throws Exception {
        mockMvc.perform(get("/api/profiles/9999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/listings/9999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/listings/by-owner/9999")).andExpect(status().isNotFound());

        mockMvc.perform(put("/api/profiles/9999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ghost",
                                  "email": "ghost@example.test",
                                  "description": "Missing",
                                  "tags": ["south-district"]
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/profiles/9999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Updated"
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Broken hinge",
                                  "description": "Door hinge loose",
                                  "tags": ["carpentry"],
                                  "ownerId": 9999
                                }
                                """))
                .andExpect(status().isNotFound());

        long samId = createProfile("Sam Patel", "sam@example.test", "North District", "[\"north-district\"]");
        long listingId = createListing("Broken hinge", "Door hinge loose", "[\"carpentry\"]", samId);

        mockMvc.perform(put("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Broken hinge",
                                  "description": "Door hinge loose",
                                  "tags": ["carpentry"],
                                  "ownerId": 9999
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerId": 9999
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidInputsAndBlankTagSearchesReturn400() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": " ",
                                  "email": "not-an-email",
                                  "description": "",
                                  "tags": []
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sam Patel",
                                  "email": "sam@example.test",
                                  "description": "North District",
                                  "tags": ["north-district", " "]
                                }
                                """))
                .andExpect(status().isBadRequest());

        long samId = createProfile("Sam Patel", "sam@example.test", "North District", "[\"north-district\"]");

        mockMvc.perform(patch("/api/profiles/{id}", samId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", samId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tags": []
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking tap",
                                  "description": "Leak",
                                  "tags": ["plumbing"],
                                  "ownerId": -1
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   ")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", "")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/not-a-number")).andExpect(status().isBadRequest());
    }

    @Test
    void tagSearchReturnsEmptyArrayWhenNoMatchesAndMatchesWholeTagDistinctly() throws Exception {
        // Persist mixed-case variants directly at repository layer to verify JPQL DISTINCT and LOWER().
        CustomerProfile saved = customerProfileRepository.saveAndFlush(new CustomerProfile(
                "Alex Rivera",
                "alex@example.test",
                "Customer in West District",
                Set.of("North-District", "north-district")
        ));

        List<CustomerProfile> matches = customerProfileRepository.findDistinctByTag("NORTH-DISTRICT");
        assertThat(matches).extracting(CustomerProfile::getId).containsExactly(saved.getId());

        mockMvc.perform(get("/api/profiles/search").param("tag", "north-district"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(saved.getId()));

        mockMvc.perform(get("/api/profiles/search").param("tag", "north"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/search").param("tag", "roofing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private long createProfile(String name, String email, String description, String tagsJson) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "description": "%s",
                  "tags": %s
                }
                """.formatted(name, email, description, tagsJson);

        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private long createListing(String title, String description, String tagsJson, long ownerId) throws Exception {
        String body = """
                {
                  "title": "%s",
                  "description": "%s",
                  "tags": %s,
                  "ownerId": %d
                }
                """.formatted(title, description, tagsJson, ownerId);

        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }
}
