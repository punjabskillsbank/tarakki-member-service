package com.tarakki.member.filter;

import com.tarakki.common.security.PermissionCodes;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SupportServiceFilterTest {

    private SupportServiceFilter supportServiceFilter;

    @Mock
    private FilterChain filterChain;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private UUID memberId;

    @BeforeEach
    void setUp() {
        supportServiceFilter = new SupportServiceFilter();
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        memberId = UUID.randomUUID();
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldAllowDesignatedGetEndpointWhenValidHeaderPresent() throws Exception {
        request.setMethod("GET");
        request.setRequestURI("/api/members/" + memberId);
        request.addHeader(SupportServiceFilter.INTERNAL_SERVICE_HEADER, SupportServiceFilter.EXPECTED_SERVICE_ID);

        supportServiceFilter.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(SupportServiceFilter.EXPECTED_SERVICE_ID, authentication.getPrincipal());
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority -> PermissionCodes.CAN_READ_ANY_MEMBER_PROFILE.equals(authority.getAuthority())));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldAllowDesignatedGetEndpointWhenAlreadyAuthenticatedByJwt() throws Exception {
        request.setMethod("GET");
        request.setRequestURI("/api/members/" + memberId);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(memberId.toString(), null, List.of()));

        supportServiceFilter.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldRejectDesignatedGetEndpointWith403WhenHeaderMissing() throws Exception {
        request.setMethod("GET");
        request.setRequestURI("/api/members/" + memberId);

        supportServiceFilter.doFilter(request, response, filterChain);

        assertEquals(403, response.getStatus());
        verifyNoInteractions(filterChain);
    }

    @Test
    void shouldRejectDesignatedGetEndpointWith403WhenHeaderInvalid() throws Exception {
        request.setMethod("GET");
        request.setRequestURI("/api/members/" + memberId);
        request.addHeader(SupportServiceFilter.INTERNAL_SERVICE_HEADER, "another-service");

        supportServiceFilter.doFilter(request, response, filterChain);

        assertEquals(403, response.getStatus());
        verifyNoInteractions(filterChain);
    }

    @Test
    void shouldRejectDesignatedGetEndpointWith403WhenHeaderEmpty() throws Exception {
        request.setMethod("GET");
        request.setRequestURI("/api/members/" + memberId);
        request.addHeader(SupportServiceFilter.INTERNAL_SERVICE_HEADER, "");

        supportServiceFilter.doFilter(request, response, filterChain);

        assertEquals(403, response.getStatus());
        verifyNoInteractions(filterChain);
    }

    @Test
    void shouldPassThroughOtherGetEndpointsWithoutHeader() throws Exception {
        request.setMethod("GET");
        request.setRequestURI("/api/members");

        supportServiceFilter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldPassThroughEmailLookupEndpointWithoutHeader() throws Exception {
        request.setMethod("GET");
        request.setRequestURI("/api/members/email/user@example.com");

        supportServiceFilter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldPassThroughNonGetMethodsOnSamePathWithoutHeader() throws Exception {
        for (String method : new String[]{"POST", "PUT", "PATCH", "DELETE"}) {
            MockHttpServletRequest nonGetRequest = new MockHttpServletRequest(method, "/api/members/" + memberId);
            MockHttpServletResponse nonGetResponse = new MockHttpServletResponse();

            supportServiceFilter.doFilter(nonGetRequest, nonGetResponse, filterChain);

            verify(filterChain).doFilter(nonGetRequest, nonGetResponse);
        }
    }

    @Test
    void shouldNotMatchTrailingSlashOrExtraSegmentsOrEncodedSegments() throws Exception {
        String[] nonMatchingPaths = {
                "/api/members/" + memberId + "/",
                "/api/members/" + memberId + "/extra",
                "/api/members/not-a-uuid",
                "/api/members/%2e%2e"
        };

        for (String path : nonMatchingPaths) {
            MockHttpServletRequest pathRequest = new MockHttpServletRequest("GET", path);
            MockHttpServletResponse pathResponse = new MockHttpServletResponse();

            supportServiceFilter.doFilter(pathRequest, pathResponse, filterChain);

            verify(filterChain).doFilter(pathRequest, pathResponse);
        }
    }
}
