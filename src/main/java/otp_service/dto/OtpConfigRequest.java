package otp_service.dto;

public class OtpConfigRequest {
    private Integer lifetimeSeconds;
    private Integer codeLength;

    public Integer getLifetimeSeconds() { return lifetimeSeconds; }
    public void setLifetimeSeconds(Integer lifetimeSeconds) { this.lifetimeSeconds = lifetimeSeconds; }
    public Integer getCodeLength() { return codeLength; }
    public void setCodeLength(Integer codeLength) { this.codeLength = codeLength; }
}
