package com.goldyemen.simexplorer;

import android.Manifest;
import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.TelephonyManager;
import android.se.omapi.SEService;
import android.se.omapi.Reader;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;

public class MainActivity extends Activity {

private LinearLayout content;
private TelephonyManager telephony;
private SEService seService;

private TextView omapiResult;

private final int permissionRequest = 100;

@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    telephony = (TelephonyManager)
            getSystemService(Context.TELEPHONY_SERVICE);

    buildInterface();

    if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE)
            == PackageManager.PERMISSION_GRANTED) {
        showInformation();
    } else {
        requestPermissions(
                new String[]{Manifest.permission.READ_PHONE_STATE},
                permissionRequest
        );
    }
}

private void buildInterface() {

    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(Color.rgb(10, 22, 40));

    content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    content.setPadding(24, 30, 24, 30);

    scroll.addView(content);
    setContentView(scroll);

    TextView title = new TextView(this);
    title.setText("SIM Explorer");
    title.setTextSize(28);
    title.setTypeface(null, Typeface.BOLD);
    title.setTextColor(Color.rgb(255, 215, 0));
    title.setGravity(Gravity.CENTER);
    content.addView(title);

    TextView subtitle = new TextView(this);
    subtitle.setText("أداة متقدمة لفحص وتشخيص شرائح الاتصال");
    subtitle.setTextSize(15);
    subtitle.setTextColor(Color.WHITE);
    subtitle.setGravity(Gravity.CENTER);
    subtitle.setPadding(0, 10, 0, 25);
    content.addView(subtitle);

    Button refresh = new Button(this);
    refresh.setText("إعادة فحص الشريحة");
    content.addView(refresh);

    refresh.setOnClickListener(v -> showInformation());
}

private TextView addCard(String heading, String value) {

    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setPadding(18, 15, 18, 15);
    card.setBackgroundColor(Color.rgb(23, 39, 61));

    LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );

    params.setMargins(0, 12, 0, 0);
    card.setLayoutParams(params);

    TextView title = new TextView(this);
    title.setText(heading);
    title.setTextColor(Color.rgb(255, 215, 0));
    title.setTextSize(16);
    title.setTypeface(null, Typeface.BOLD);

    TextView result = new TextView(this);
    result.setText(value);
    result.setTextColor(Color.WHITE);
    result.setTextSize(15);
    result.setPadding(0, 8, 0, 0);

    card.addView(title);
    card.addView(result);
    content.addView(card);

    return result;
}

private void showInformation() {

    if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE)
            != PackageManager.PERMISSION_GRANTED) {
        requestPermissions(
                new String[]{Manifest.permission.READ_PHONE_STATE},
                permissionRequest
        );
        return;
    }

    if (content.getChildCount() > 3) {
        content.removeViews(3, content.getChildCount() - 3);
    }

    try {

        int simState = telephony.getSimState();

        String simStatus;

        switch (simState) {
            case TelephonyManager.SIM_STATE_READY:
                simStatus = "جاهزة";
                break;
            case TelephonyManager.SIM_STATE_ABSENT:
                simStatus = "لا توجد شريحة";
                break;
            case TelephonyManager.SIM_STATE_PIN_REQUIRED:
                simStatus = "تحتاج PIN";
                break;
            case TelephonyManager.SIM_STATE_PUK_REQUIRED:
                simStatus = "تحتاج PUK";
                break;
            default:
                simStatus = "غير معروفة";
        }

        addCard("حالة الشريحة", simStatus);

        addCard("مشغل الشريحة",
                safe(telephony.getSimOperatorName()));

        addCard("رمز مشغل الشريحة",
                safe(telephony.getSimOperator()));

        addCard("مشغل الشبكة",
                safe(telephony.getNetworkOperatorName()));

        addCard("رمز الشبكة",
                safe(telephony.getNetworkOperator()));

        int networkType = telephony.getDataNetworkType();

        addCard("نوع شبكة البيانات",
                networkName(networkType));

        addCard("حالة الإنترنت",
                dataState(telephony.getDataState()));

        addCard("التجوال",
                telephony.isNetworkRoaming()
                        ? "مفعّل" : "غير مفعّل");

        addCard("عدد منافذ الشرائح",
                String.valueOf(telephony.getPhoneCount()));

        addCard("تشخيص IMS و VoLTE",
                "لا يمكن للتطبيق العادي تأكيد تسجيل IMS "
                + "أو حالة VoLTE دون صلاحيات خاصة من النظام أو المشغل.");

        omapiResult = addCard(
                "فحص OMAPI و Secure Element",
                "جارٍ فحص الخدمة..."
        );

        checkOmapi();

    } catch (Exception e) {

        addCard("خطأ في الفحص",
                "تعذر قراءة بعض المعلومات: " + e.getMessage());
    }
}

private void checkOmapi() {

    if (Build.VERSION.SDK_INT < 28) {
        omapiResult.setText(
                "هذا الإصدار من Android لا يدعم واجهة OMAPI."
        );
        return;
    }

    try {

        if (seService != null) {
            seService.shutdown();
            seService = null;
        }

        seService = new SEService(
                this,
                getMainExecutor(),
                () -> runOnUiThread(() -> {

                    try {

                        if (seService == null ||
                                !seService.isConnected()) {
                            omapiResult.setText(
                                    "تعذر الاتصال بخدمة Secure Element."
                            );
                            return;
                        }

                        Reader[] readers = seService.getReaders();

                        if (readers.length == 0) {
                            omapiResult.setText(
                                    "الخدمة متاحة، لكن لم يتم العثور "
                                    + "على قارئات Secure Element."
                            );
                            return;
                        }

                        StringBuilder result = new StringBuilder();

                        for (Reader reader : readers) {

                            result.append("القارئ: ")
                                    .append(reader.getName())
                                    .append("\n");

                            result.append("وجود العنصر الآمن: ")
                                    .append(
                                            reader.isSecureElementPresent()
                                                    ? "نعم" : "لا"
                                    )
                                    .append("\n\n");
                        }

                        omapiResult.setText(result.toString());

                    } catch (Exception e) {

                        omapiResult.setText(
                                "تعذر قراءة القارئات: "
                                + e.getMessage()
                        );
                    }
                })
        );

    } catch (Exception e) {

        omapiResult.setText(
                "خدمة OMAPI غير متاحة أو رفض النظام الوصول إليها."
        );
    }
}

private String safe(String value) {
    return value == null || value.isEmpty()
            ? "غير متاح" : value;
}

private String networkName(int type) {

    switch (type) {

        case TelephonyManager.NETWORK_TYPE_LTE:
            return "4G LTE";

        case TelephonyManager.NETWORK_TYPE_LTE_CA:
            return "4G LTE Advanced";

        case TelephonyManager.NETWORK_TYPE_NR:
            return "5G";

        case TelephonyManager.NETWORK_TYPE_HSPA:
        case TelephonyManager.NETWORK_TYPE_HSPAP:
            return "3G HSPA";

        case TelephonyManager.NETWORK_TYPE_HSDPA:
            return "3G HSDPA";

        case TelephonyManager.NETWORK_TYPE_HSUPA:
            return "3G HSUPA";

        case TelephonyManager.NETWORK_TYPE_UMTS:
            return "3G UMTS";

        case TelephonyManager.NETWORK_TYPE_EDGE:
            return "2G EDGE";

        case TelephonyManager.NETWORK_TYPE_GPRS:
            return "2G GPRS";

        case TelephonyManager.NETWORK_TYPE_GSM:
            return "2G GSM";

        case TelephonyManager.NETWORK_TYPE_UNKNOWN:
            return "غير معروف حالياً (0)";

        default:
            return "نوع آخر (" + type + ")";
    }
}

private String dataState(int state) {

    switch (state) {

        case TelephonyManager.DATA_CONNECTED:
            return "متصل";

        case TelephonyManager.DATA_CONNECTING:
            return "جارٍ الاتصال";

        case TelephonyManager.DATA_DISCONNECTED:
            return "غير متصل";

        case TelephonyManager.DATA_SUSPENDED:
            return "معلّق";

        default:
            return "غير معروف";
    }
}

@Override
protected void onDestroy() {

    if (seService != null) {
        seService.shutdown();
        seService = null;
    }

    super.onDestroy();
}

@Override
public void onRequestPermissionsResult(
        int requestCode,
        String[] permissions,
        int[] grantResults) {

    super.onRequestPermissionsResult(
            requestCode, permissions, grantResults);

    if (requestCode == permissionRequest
            && grantResults.length > 0
            && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

        showInformation();
    }
}

}
