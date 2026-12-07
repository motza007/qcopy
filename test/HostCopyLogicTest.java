import com.pmdeveloper.qcopy.CopyCore;
import com.pmdeveloper.qcopy.CopyModels.InkColor;
import com.pmdeveloper.qcopy.CopyModels.RedactBox;
import com.pmdeveloper.qcopy.CopyModels.RedactStyle;
import com.pmdeveloper.qcopy.CopyModels.WatermarkConfig;

public class HostCopyLogicTest {

    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("FAILED: " + msg);
        }
    }

    public static void main(String[] args) {
        // 1. Clamping & inverted drag coordinates
        RedactBox box = new RedactBox(0.8f, 0.7f, 0.2f, 0.3f, RedactStyle.BLUR);
        check(Math.abs(box.left - 0.2f) < 1e-4, "left ordered");
        check(Math.abs(box.right - 0.8f) < 1e-4, "right ordered");
        check(Math.abs(box.top - 0.3f) < 1e-4, "top ordered");
        check(Math.abs(box.bottom - 0.7f) < 1e-4, "bottom ordered");
        check(box.style == RedactStyle.BLUR, "style preserved");

        // 2. Minimum tap box expansion + clamp01
        RedactBox tiny = new RedactBox(-0.5f, 0.99f, -0.49f, 1.2f, RedactStyle.BLACK_BAR);
        check(tiny.left >= 0f && tiny.right <= 1f, "clamped X 0..1");
        check(tiny.top >= 0f && tiny.bottom <= 1f, "clamped Y 0..1");
        check((tiny.right - tiny.left) >= 0.04f, "min width expanded");

        // 3. Watermark formatting
        WatermarkConfig cfg = new WatermarkConfig();
        cfg.headerText = "สำเนาถูกต้อง";
        cfg.purposeText = "ใช้สำหรับเปิดบัญชีธนาคารเท่านั้น";
        cfg.dateText = "07/12/2026";
        check("สำเนาถูกต้อง".equals(CopyCore.buildPrimaryLine(cfg)), "header match");
        check("ใช้สำหรับเปิดบัญชีธนาคารเท่านั้น  (07/12/2026)".equals(CopyCore.buildPurposeWithDate(cfg)),
                "purpose+date format");

        // 4. Presets non-empty
        check(CopyCore.PURPOSE_PRESETS_TH.length >= 5, "TH presets present");
        check(CopyCore.PURPOSE_PRESETS_EN.length >= 5, "EN presets present");
        check(InkColor.BLUE.argb == 0xFF1D4ED8, "blue ink ARGB");

        System.out.println("HostCopyLogicTest: ALL 4 TESTS PASSED");
    }
}
