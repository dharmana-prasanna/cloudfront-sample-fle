package com.example.fle.order;

import com.example.fle.crypto.FilePrivateKeySource;
import com.example.fle.crypto.FleEncryptor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CheckoutControllerTest {

    private static Path keyPath;

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();
        String pem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(pair.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        keyPath = Files.createTempDirectory("fle-keys").resolve("private_key_pkcs8.pem");
        Files.writeString(keyPath, pem);

        registry.add("fle.private-key-path", () -> keyPath.toString());
        registry.add("fle.local-simulator", () -> "false");
        registry.add("fle.provider-name", () -> "PaymentProvider");
        registry.add("fle.key-name", () -> "PaymentPublicKey");
    }

    @Autowired
    MockMvc mockMvc;

    @Test
    void checkoutDecryptsOnlyInsidePaymentServiceAndNeverReturnsPan() throws Exception {
        String ciphertext = new FleEncryptor(
                new FilePrivateKeySource(keyPath).load(),
                "PaymentProvider",
                "PaymentPublicKey")
                .encrypt("4111-2222-3333-4444");

        mockMvc.perform(post("/checkout")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("id", "123")
                        .param("total", "$50")
                        .param("credit_card", ciphertext))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AUTHORIZED"))
                .andExpect(jsonPath("$.orderId").value("123"))
                .andExpect(jsonPath("$.cardCiphertextPreview").value(containsString("...")))
                .andExpect(content().string(not(containsString("4111-2222-3333-4444"))));
    }
}
