package com.example.cashflow;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cashflow.model.Transaction;
import com.google.android.material.button.MaterialButton;

import java.util.Date;
import java.util.UUID;

import io.realm.Realm;

public class AddTransactionActivity extends AppCompatActivity {

    private EditText amountInput;
    private EditText descriptionInput;
    private RadioButton incomeRadioButton;
    private Realm realm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        realm = Realm.getDefaultInstance();

        amountInput = findViewById(R.id.amount_input);
        descriptionInput = findViewById(R.id.description_input);
        incomeRadioButton = findViewById(R.id.income_radio_button);

        ImageButton backButton = findViewById(R.id.back_button);
        backButton.setOnClickListener(v -> {
            finish();
        });

        MaterialButton saveButton = findViewById(R.id.save_transaction_button);
        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveTransaction();
            }
        });

        MaterialButton resetButton = findViewById(R.id.reset_button);
        resetButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetFields();
            }
        });

        MaterialButton backButtonText = findViewById(R.id.back_button_text);
        backButtonText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void saveTransaction() {
        String amountString = amountInput.getText().toString();
        String descriptionString = descriptionInput.getText().toString();

        if (amountString.isEmpty()) {
            amountInput.setError("Amount cannot be empty");
            return;
        }

        if (descriptionString.isEmpty()) {
            descriptionInput.setError("Description cannot be empty");
            return;
        }

        realm.executeTransaction(new Realm.Transaction() {
            @Override
            public void execute(Realm realm) {
                Transaction transaction = realm.createObject(Transaction.class, UUID.randomUUID().toString());
                transaction.setAmount(Double.parseDouble(amountString));
                transaction.setTitle(descriptionString);
                transaction.setIncome(incomeRadioButton.isChecked());
                transaction.setTimestamp(new Date().getTime());
            }
        });
        finish();
    }

    private void resetFields() {
        amountInput.setText("");
        descriptionInput.setText("");
        incomeRadioButton.setChecked(true);
        Toast.makeText(this, "Input cleared", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (realm != null) {
            realm.close();
        }
    }
}
