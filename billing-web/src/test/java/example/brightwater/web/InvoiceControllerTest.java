package example.brightwater.web;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import example.brightwater.services.CallbackVerifier;
import example.brightwater.services.InvoiceService;

@WebMvcTest(controllers = InvoiceController.class, properties = { "OIDC_ISSUER_URI=https://login.example/test",
        "OIDC_AUDIENCE=api://billing" })
@Import({ SecurityConfig.class, SignedInCustomer.class, InvoiceService.class, CallbackVerifier.class })
class InvoiceControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private example.brightwater.data.InvoiceRepository repository;

    @MockitoBean
    private example.brightwater.services.PaymentClient payments;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void refusesAnonymousRequests() throws Exception {
        mvc.perform(get("/api/customers/1/invoices")).andExpect(status().isUnauthorized());
    }

    @Test
    void listsTheSignedInCustomersInvoices() throws Exception {
        mvc.perform(get("/api/customers/1/invoices").with(jwt().jwt(j -> j.claim("customer_id", 1L))))
                .andExpect(status().isOk());
    }

    @Test
    void refusesACrossCustomerRequest() throws Exception {
        mvc.perform(get("/api/customers/2/invoices").with(jwt().jwt(j -> j.claim("customer_id", 1L))))
                .andExpect(status().isForbidden());
        verify(repository, never()).forCustomer(anyLong(), anyString());
    }

    @Test
    void refusesATokenWithoutACustomer() throws Exception {
        mvc.perform(get("/api/customers/1/invoices").with(jwt())).andExpect(status().isForbidden());
    }

    @Test
    void refusesAnUnsignedCallback() throws Exception {
        mvc.perform(post("/api/payments/callback").contentType(MediaType.APPLICATION_JSON)
                .content("{\"invoiceId\":1,\"reference\":\"x\",\"amount\":\"1.00\"}"))
                .andExpect(status().isBadRequest());
        verify(repository, never()).markPaid(anyLong(), any());
        verify(repository, never()).findById(anyLong());
    }
}
