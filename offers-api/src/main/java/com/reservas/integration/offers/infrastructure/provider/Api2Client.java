package com.reservas.integration.offers.infrastructure.provider;

import io.quarkus.rest.client.reactive.ClientBasicAuth;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.math.BigDecimal;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** HTTP contract of API2. JAXB needs mutable classes instead of records. */
@Path("/conversions")
@RegisterRestClient(configKey = "api2")
@ClientBasicAuth(username = "${providers.api2.username}", password = "${providers.api2.password}")
@Consumes(MediaType.APPLICATION_XML)
@Produces(MediaType.APPLICATION_XML)
interface Api2Client {

  @POST
  XmlResponse convert(XmlRequest request);

  @XmlRootElement(name = "XML")
  class XmlRequest {
    @XmlElement(name = "From")
    public String from;

    @XmlElement(name = "To")
    public String to;

    @XmlElement(name = "Amount")
    public BigDecimal amount;
  }

  @XmlRootElement(name = "XML")
  class XmlResponse {
    @XmlElement(name = "Result")
    public BigDecimal result;
  }
}
