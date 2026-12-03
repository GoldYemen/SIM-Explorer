package com.goldyemen.simexplorer;

import android.Manifest;
import android.app.Activity;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.telephony.TelephonyManager;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;

public class MainActivity extends Activity {

private LinearLayout content;
private TelephonyManager telephony;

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
    subtitle.setText("أداة فحص وتشخيص شرائح الاتصال");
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

private void addCard(String heading, String value) {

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

    content.removeViews(3, content.getChildCount() - 3);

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

        addCard("نوع الشبكة",
                networkName(telephony.getDataNetworkType()));

        addCard("حالة الإنترنت",
                dataState(telephony.getDataState()));

        addCard("التجوال",
                telephony.isNetworkRoaming() ? "مفعّل" : "غير مفعّل");

        addCard("عدد منافذ الشرائح",
                String.valueOf(telephony.getPhoneCount()));

        addCard("تشخيص المكالمات",
                "لا يمكن تحديد تفعيل خدمة المكالمات أو VoLTE "
                + "من هذه المعلومات وحدها. يلزم اختبار الاتصال.");

    } catch (SecurityException e) {

        addCard("خطأ الصلاحيات",
                "لم يسمح النظام بقراءة معلومات الشريحة.");

    } catch (Exception e) {

        addCard("خطأ",
                "تعذر إكمال الفحص: " + e.getMessage());
    }
}

private String safe(String value) {
    return (value == null || value.isEmpty())
            ? "غير متاح" : value;
}

private String networkName(int type) {

    switch (type) {
        case TelephonyManager.NETWORK_TYPE_LTE:
            return "4G LTE";
        case TelephonyManager.NETWORK_TYPE_NR:
            return "5G";
        case TelephonyManager.NETWORK_TYPE_HSPA:
        case TelephonyManager.NETWORK_TYPE_HSPAP:
            return "3G HSPA";
        case TelephonyManager.NETWORK_TYPE_UMTS:
            return "3G";
        case TelephonyManager.NETWORK_TYPE_EDGE:
            return "2G EDGE";
        case TelephonyManager.NETWORK_TYPE_GPRS:
            return "2G GPRS";
        default:
            return "غير معروف (" + type + ")";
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
    } else {
        addCard("الصلاحية مطلوبة",
                "اسمح للتطبيق بقراءة حالة الشريحة.");
    }
}

}
