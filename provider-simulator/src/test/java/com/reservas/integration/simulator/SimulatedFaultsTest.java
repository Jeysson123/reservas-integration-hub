package com.reservas.integration.simulator;

import static com.reservas.integration.simulator.ProviderApisTest.call;
import static org.hamcrest.Matchers.containsString;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestProfile(SimulatedFaultsTest.Faults.class)
class SimulatedFaultsTest {

  @Test
  void apiNotServedByThisInstanceIsNotFound() {
    call("api1", "api1-client", "api1-demo", "USD", "DOP", "10").statusCode(404);
  }

  @Test
  void invalidFaultAnswersGarbage() {
    call("api2", "api2-client", "api2-demo", "USD", "DOP", "10")
        .statusCode(200)
        .body(containsString("this is not a valid payload"));
  }

  @Test
  void errorFaultAnswersServerError() {
    call("api3", "api3-client", "api3-demo", "USD", "DOP", "10").statusCode(500);
  }

  public static class Faults implements QuarkusTestProfile {
    @Override
    public Map<String, String> getConfigOverrides() {
      return Map.of(
          "simulator.served", "api2,api3",
          "simulator.apis.api2.fault", "INVALID",
          "simulator.apis.api3.fault", "ERROR");
    }
  }
}
