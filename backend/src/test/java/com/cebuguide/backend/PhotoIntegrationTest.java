package com.cebuguide.backend;

import com.cebuguide.backend.exception.ExternalServiceException;
import com.cebuguide.backend.integration.ImageStorageClient.StoredImage;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Spot photos and the Cloudinary integration, including what happens when the outside service fails. */
class PhotoIntegrationTest extends AbstractApiTest {

    // The first bytes of a real JPEG file: the server checks the content, not the file name.
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 'J', 'F', 'I', 'F'};

    private MockMultipartFile file(String name, String type, byte[] bytes) {
        return new MockMultipartFile("file", name, type, bytes);
    }

    /** The photo address of a brand-new spot, so every test starts with no photos. */
    private String photosUrl() {
        return "/api/admin/spots/" + newSpot().getId() + "/photos";
    }

    @Test
    void uploadingAValidJpeg_savesTheReference() throws Exception {
        when(imageStorage.upload(any(byte[].class), anyString(), anyString()))
                .thenReturn(new StoredImage("cebuguide/spots/abc", "https://res.cloudinary.com/demo/image/upload/abc.jpg"));

        mvc.perform(multipart(photosUrl()).file(file("beach.jpg", "image/jpeg", JPEG)).header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.photos.length()").value(1))
                // Pictures are delivered in an optimized size (NFR-005).
                .andExpect(jsonPath("$.photos[0].url").value(containsString("f_auto,q_auto")));
    }

    @Test
    void whenThePhotoServiceIsDown_theApiAnswers502_notACrash() throws Exception {
        when(imageStorage.upload(any(byte[].class), anyString(), anyString()))
                .thenThrow(new ExternalServiceException("The photo service is not responding. Please try again later."));

        mvc.perform(multipart(photosUrl()).file(file("beach.jpg", "image/jpeg", JPEG)).header("Authorization", bearer(adminToken())))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.message").value("The photo service is not responding. Please try again later."));
    }

    @Test
    void aFileThatIsNotAnImage_isRefusedBeforeCallingTheService() throws Exception {
        byte[] text = "this is only text".getBytes();
        mvc.perform(multipart(photosUrl()).file(file("fake.jpg", "image/jpeg", text)).header("Authorization", bearer(adminToken())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.file").exists());
        verifyNoInteractions(imageStorage);
    }

    @Test
    void touristCannotUploadPhotos_returns403() throws Exception {
        mvc.perform(multipart(photosUrl()).file(file("beach.jpg", "image/jpeg", JPEG)).header("Authorization", bearer(newTouristToken())))
                .andExpect(status().isForbidden());
        verifyNoInteractions(imageStorage);
    }

    @Test
    void removingAPhoto_stillWorksWhenCloudinaryCannotDeleteIt() throws Exception {
        when(imageStorage.upload(any(byte[].class), anyString(), anyString()))
                .thenReturn(new StoredImage("cebuguide/spots/xyz", "https://res.cloudinary.com/demo/image/upload/xyz.jpg"));
        doThrow(new ExternalServiceException("The photo service could not delete the image.")).when(imageStorage).delete(anyString());
        String admin = adminToken();
        String url = photosUrl();

        String uploaded = mvc.perform(multipart(url).file(file("beach.jpg", "image/jpeg", JPEG)).header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long photoId = idOf(uploaded, "$.photos[0].id");

        mvc.perform(delete(url + "/" + photoId).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.photos.length()").value(0));
    }
}
