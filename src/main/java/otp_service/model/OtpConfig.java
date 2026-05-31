package otp_service.model;

import java.time.LocalDateTime;

public class OtpConfig {
    private Long id;
    private Integer lifetimeSeconds;
    private Integer codeLength;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getLifetimeSeconds() { return lifetimeSeconds; }
    public void setLifetimeSeconds(Integer lifetimeSeconds) { this.lifetimeSeconds = lifetimeSeconds; }
    public Integer getCodeLength() { return codeLength; }
    public void setCodeLength(Integer codeLength) { this.codeLength = codeLength; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
