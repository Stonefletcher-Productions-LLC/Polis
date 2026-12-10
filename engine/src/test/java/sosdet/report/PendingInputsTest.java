package sosdet.report;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class PendingInputsTest {

    @Test
    void saveBoundaryPreservesOnlyUnappliedTransfersInOrder() {
        ReportLayout layout = new ReportLayout(new int[Count.values().length]);
        double[] values = new double[layout.size()];
        Input applied = new Input(InputKind.SOLDIER_JOINS, 1, new byte[] {1});
        Input inFlight = new Input(InputKind.SOLDIER_JOINS, 2, new byte[] {2});
        Input unstamped = new Input(InputKind.SOLDIER_JOINS, 3, new byte[] {3});
        Reports live = new Reports();
        live.stamp(new CityReport(layout, 0, 30, 60, values, List.of(applied)));
        live.stamp(new CityReport(layout, 0, 60, 90, values, List.of(inFlight)));
        live.applyDue(60);

        List<Input> restored = PendingInputs.load(PendingInputs.save(live, List.of(unstamped)));
        Reports resumed = new Reports();
        resumed.stamp(new CityReport(layout, 0, 1, 1, values, restored));
        List<Input> delivered = new ArrayList<>();
        resumed.applyDue(1, report -> delivered.addAll(report.inputs));
        resumed.applyDue(2, report -> delivered.addAll(report.inputs));
        assertEquals(List.of(inFlight, unstamped), delivered);

        delivered.clear();
        live.applyDue(90, report -> delivered.addAll(report.inputs));
        assertEquals(List.of(inFlight), delivered);
    }
}
