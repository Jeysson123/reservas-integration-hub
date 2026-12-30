package com.reservas.integration.simulator;

import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.math.BigDecimal;

/** API2: XML in, the converted amount out as XML. */
@Path("/api2/conversions")
@RolesAllowed("API2")
@RunOnVirtualThread
@Consumes(MediaType.APPLICATION_XML)
@Produces(MediaType.APPLICATION_XML)
public class Api2Resource {

  private final RateTable rates;

  public Api2Resource(RateTable rates) {
    this.rates = rates;
  }

  @POST
  public ConversionResponse convert(@NotNull @Valid ConversionRequest request) {
    ConversionResponse response = new ConversionResponse();
    response.result =
        rates
            .total("api2", request.from, request.to, request.amount)
            .orElseThrow(() -> new ClientErrorException("Unsupported currency pair", 422));
    return response;
  }

  /** Request body. JAXB needs a mutable class. */
  @XmlRootElement(name = "XML")
  public static class ConversionRequest {
    @NotBlank
    @XmlElement(name = "From")
    public String from;

    @NotBlank
    @XmlElement(name = "To")
    public String to;

    @NotNull
    @Positive
    @XmlElement(name = "Amount")
    public BigDecimal amount;
  }

  /** Response body. */
  @XmlRootElement(name = "XML")
  public static class ConversionResponse {
    @XmlElement(name = "Result")
    public BigDecimal result;
  }
}
