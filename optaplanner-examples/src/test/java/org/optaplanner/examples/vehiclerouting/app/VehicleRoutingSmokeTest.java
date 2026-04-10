package org.optaplanner.examples.vehiclerouting.app;

import java.util.stream.Stream;

import org.optaplanner.core.api.score.buildin.hardsoftlong.HardSoftLongScore;
import org.optaplanner.core.api.score.stream.ConstraintStreamImplType;
import org.optaplanner.examples.common.app.SolverSmokeTest;
import org.optaplanner.examples.vehiclerouting.domain.VehicleRoutingSolution;

class VehicleRoutingSmokeTest extends SolverSmokeTest<VehicleRoutingSolution, HardSoftLongScore> {

    private static final String CVRPTW_25_CUSTOMERS = "data/vehiclerouting/unsolved/cvrptw-25customers.json";

    @Override
    protected VehicleRoutingApp createCommonApp() {
        return new VehicleRoutingApp();
    }

    @Override
    protected Stream<TestData<HardSoftLongScore>> testData() {
        return Stream.of(
                TestData.of(ConstraintStreamImplType.DROOLS, CVRPTW_25_CUSTOMERS,
                        HardSoftLongScore.ofSoft(-1000000000000L),
                        HardSoftLongScore.ofSoft(-1000000000000L)),
                TestData.of(ConstraintStreamImplType.BAVET, CVRPTW_25_CUSTOMERS,
                        HardSoftLongScore.ofSoft(-1000000000000L),
                        HardSoftLongScore.ofSoft(-1000000000000L)));
    }
}
