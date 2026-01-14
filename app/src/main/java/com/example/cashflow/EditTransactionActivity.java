package com.example.cashflow;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cashflow.model.Transaction;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import io.realm.Realm;

public class EditTransactionActivity extends AppCompatActivity {

    private Realm realm;
    private Transaction transaction;

    private TextInputEditText amountInput;
    private TextInputEditText descriptionInput;
    private RadioGroup typeRadioGroup;
    private RadioButton incomeRadioButton;
    private RadioButton expenseRadioButton;

    private double originalAmount;
    private String originalDescription;
    private boolean originalIsIncome;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_transaction);

        realm = Realm.getDefaultInstance();

        amountInput = findViewById(R.id.amount_input);
        descriptionInput = findViewById(R.id.description_input);
        typeRadioGroup = findViewById(R.id.type_radio_group);
        incomeRadioButton = findViewById(R.id.income_radio_button);
        expenseRadioButton = findViewById(R.id.expense_radio_button);

        ImageButton backButton = findViewById(R.id.back_button);
        backButton.setOnClickListener(v -> {
            finish();
        });

        String transactionId = getIntent().getStringExtra("TRANSACTION_ID");
        transaction = realm.where(Transaction.class).equalTo("id", transactionId).findFirst();

        if (transaction != null) {
            originalAmount = transaction.getAmount();
            originalDescription = transaction.getTitle();
            originalIsIncome = transaction.isIncome();

            populateFields();
        }

        MaterialButton saveButton = findViewById(R.id.save_button);
        saveButton.setOnClickListener(v -> saveTransaction());

        MaterialButton deleteButton = findViewById(R.id.delete_button);
        deleteButton.setOnClickListener(v -> deleteTransaction());

        MaterialButton cancelButton = findViewById(R.id.cancel_button);
        cancelButton.setOnClickListener(v -> finish());

        MaterialButton undoButton = findViewById(R.id.undo_button);
        undoButton.setOnClickListener(v -> {
            populateFields();
            Toast.makeText(this, "Changes reverted", Toast.LENGTH_SHORT).show();
        });
    }

    private void populateFields() {
        if (transaction != null) {
            amountInput.setText(String.valueOf((int) originalAmount));
            descriptionInput.setText(originalDescription);
            if (originalIsIncome) {
                incomeRadioButton.setChecked(true);
            } else {
                expenseRadioButton.setChecked(true);
            }
        }
    }

    private void saveTransaction() {
        if (transaction == null) {
            return;
        }

        String amountString = amountInput.getText().toString();
        if (amountString.isEmpty()) {
            amountInput.setError("Amount cannot be empty");
            return;
        }

        String descriptionString = descriptionInput.getText().toString();
        if (descriptionString.isEmpty()) {
            descriptionInput.setError("Description cannot be empty");
            return;
        }

        realm.executeTransaction(r -> {
            transaction.setAmount(Double.parseDouble(amountString));
            transaction.setTitle(descriptionString);
            transaction.setIncome(incomeRadioButton.isChecked());
        });

        finish();
    }

    private void deleteTransaction() {
        if (transaction == null) {
            return;
        }

        realm.executeTransaction(r -> transaction.deleteFromRealm());
        Toast.makeText(this, "Transaction deleted", Toast.LENGTH_SHORT).show();
        finish();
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
