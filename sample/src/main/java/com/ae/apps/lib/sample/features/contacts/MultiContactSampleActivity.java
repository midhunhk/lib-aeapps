package com.ae.apps.lib.sample.features.contacts;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.ae.apps.lib.multicontact.MultiContactPickerConstants;
import com.ae.apps.lib.permissions.PermissionRequester;
import com.ae.apps.lib.permissions.PermissionRequesters;
import com.ae.apps.lib.permissions.PermissionResult;
import com.ae.apps.lib.sample.R;

public class MultiContactSampleActivity extends AppCompatActivity {

    // Created before onCreate, as Activity Result launchers must be
    private final PermissionRequester contactsPermission = PermissionRequesters.permissionRequester(
            this, new String[]{Manifest.permission.READ_CONTACTS}, this::onPermissionResult);
    private static final int MULTI_CONTACT_PICKER_RESULT = 2001;
    private View requestLayout;
    private View contactsLayout;

    private String selectedContactIds = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_multi_contact_sample);

        requestLayout = findViewById(R.id.layout_need_permissions);
        contactsLayout = findViewById(R.id.text_permissions_granted);

        View requestPermissionBtn = findViewById(R.id.btn_request_permissions);
        requestPermissionBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                contactsPermission.request();
            }
        });

        View multiContactBtn = findViewById(R.id.btn_multi_contact);
        multiContactBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent multiContactPickerIntent = new Intent(getBaseContext(), MultiContactPicker.class);
                multiContactPickerIntent.putExtra(MultiContactPickerConstants.PRESELECTED_CONTACT_IDS, selectedContactIds);
                startActivityForResult(multiContactPickerIntent, MULTI_CONTACT_PICKER_RESULT);
            }
        });

        showPermissionsRequired(!contactsPermission.isGranted());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == Activity.RESULT_OK) {
            if (requestCode == MULTI_CONTACT_PICKER_RESULT && data != null) {
                selectedContactIds = data.getStringExtra(MultiContactPickerConstants.RESULT_CONTACT_IDS);
                TextView txtContactIds = findViewById(R.id.txt_contact_ids);
                txtContactIds.setText(selectedContactIds);
            }
        }
    }

    private void onPermissionResult(PermissionResult result) {
        showPermissionsRequired(!(result instanceof PermissionResult.Granted));
    }

    private void showPermissionsRequired(boolean required) {
        contactsLayout.setVisibility(required ? View.GONE : View.VISIBLE);
        requestLayout.setVisibility(required ? View.VISIBLE : View.GONE);
    }
}
