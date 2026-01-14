package com.example.cashflow;

import android.animation.Animator;
import android.animation.AnimatorInflater;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;
import com.example.cashflow.model.Transaction;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.Calendar;
import java.util.Collections;
import java.util.Locale;
import io.realm.Case;
import io.realm.Realm;
import io.realm.RealmChangeListener;
import io.realm.RealmQuery;
import io.realm.RealmResults;
import io.realm.Sort;

public class MainActivity extends AppCompatActivity implements TransactionAdapter.OnTransactionClickListener, TransactionAdapter.OnTransactionDeleteListener, TransactionAdapter.OnTransactionPinListener {

    private Realm realm;
    private TransactionAdapter transactionAdapter;
    private RecyclerView transactionsRecyclerView;
    private TextView balanceAmount;
    private TextView bankLabel;
    private TextView titleText;
    private MaterialButton incomeButton;
    private MaterialButton expenseButton;
    private MaterialButton summaryButton;
    private RealmResults<Transaction> transactions;
    private double currentBalance = 0.0;
    private MaterialButton selectedButton = null;

    private Button filterButton;
    private LinearLayout filterOptionsContainer;
    private Button allButton;
    private Button todayButton;
    private Button weekButton;
    private Button monthButton;
    private ImageButton resetButton;
    private View selectedFilterButton = null;
    private String activeDateFilter = "all";

    private enum FilterState { ALL, INCOME, EXPENSE }
    private FilterState currentFilter = FilterState.ALL;

    private Animator rightOut, leftIn, rightIn, leftOut;
    private boolean isFront = true;
    private boolean isAnimating = false;
    private View cardFront, cardBack;
    private SearchView searchView;
    private ImageView searchButton;
    private TextView noTransactionsText;
    private ValueAnimator balanceAnimator;

    private final RealmChangeListener<RealmResults<Transaction>> realmChangeListener = results -> {
        if (results.isLoaded() && results.isValid()) {
            transactionAdapter.updateData(realm.copyFromRealm(results));
            transactionsRecyclerView.scheduleLayoutAnimation();
            if (isFront && !isAnimating) {
                updateBalance();
            }
            checkEmptyState();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        realm = Realm.getDefaultInstance();

        titleText = findViewById(R.id.title_text);
        balanceAmount = findViewById(R.id.balance_amount);
        bankLabel = findViewById(R.id.bank_label);
        incomeButton = findViewById(R.id.income_button);
        expenseButton = findViewById(R.id.expense_button);
        summaryButton = findViewById(R.id.summary_button);
        transactionsRecyclerView = findViewById(R.id.transactions_recycler_view);
        filterButton = findViewById(R.id.filter_button);
        filterOptionsContainer = findViewById(R.id.filter_options_container);
        allButton = findViewById(R.id.all_button);
        todayButton = findViewById(R.id.today_button);
        weekButton = findViewById(R.id.week_button);
        monthButton = findViewById(R.id.month_button);
        resetButton = findViewById(R.id.reset_button);
        noTransactionsText = findViewById(R.id.no_transactions_text);
        transactionsRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        if (transactionsRecyclerView.getItemAnimator() instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) transactionsRecyclerView.getItemAnimator()).setSupportsChangeAnimations(false);
        }

        LayoutAnimationController animation = AnimationUtils.loadLayoutAnimation(this, R.anim.layout_animation_fall_down);
        transactionsRecyclerView.setLayoutAnimation(animation);

        transactionAdapter = new TransactionAdapter(Collections.emptyList(), this, this, this);
        transactionsRecyclerView.setAdapter(transactionAdapter);

        // Flip card setup
        cardFront = findViewById(R.id.card_front);
        cardBack = findViewById(R.id.card_back);
        View cardContainer = findViewById(R.id.card_container);

        rightOut = AnimatorInflater.loadAnimator(this, R.animator.card_flip_right_out);
        leftIn = AnimatorInflater.loadAnimator(this, R.animator.card_flip_left_in);
        leftOut = AnimatorInflater.loadAnimator(this, R.animator.card_flip_left_out);
        rightIn = AnimatorInflater.loadAnimator(this, R.animator.card_flip_right_in);

        float scale = getApplicationContext().getResources().getDisplayMetrics().density;
        cardFront.setCameraDistance(8000 * scale);
        cardBack.setCameraDistance(8000 * scale);

        cardContainer.setOnClickListener(v -> flipCard());

        incomeButton.setOnClickListener(v -> {
            filterTransactions(true);
            updateButtonSelection(incomeButton);
        });

        expenseButton.setOnClickListener(v -> {
            filterTransactions(false);
            updateButtonSelection(expenseButton);
        });

        summaryButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SummaryActivity.class);
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            startActivity(intent);
            updateButtonSelection(summaryButton);
        });

        filterButton.setOnClickListener(v -> toggleFilterOptions());

        allButton.setOnClickListener(v -> {
            activeDateFilter = "all";
            applyFilters();
            updateFilterButtonSelection(allButton);
        });

        todayButton.setOnClickListener(v -> {
            activeDateFilter = "today";
            applyFilters();
            updateFilterButtonSelection(todayButton);
        });
        weekButton.setOnClickListener(v -> {
            activeDateFilter = "week";
            applyFilters();
            updateFilterButtonSelection(weekButton);
        });
        monthButton.setOnClickListener(v -> {
            activeDateFilter = "month";
            applyFilters();
            updateFilterButtonSelection(monthButton);
        });
        resetButton.setOnClickListener(v -> loadAllTransactions());

        loadAllTransactions();

        FloatingActionButton addTransactionButton = findViewById(R.id.add_transaction_button);
        addTransactionButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddTransactionActivity.class);
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            startActivity(intent);
        });

        searchView = findViewById(R.id.search_view);
        searchButton = findViewById(R.id.search_button);
        View searchContainer = findViewById(R.id.search_container);
        ImageView closeSearchButton = findViewById(R.id.close_search_button);

        searchButton.setOnClickListener(v -> {
            titleText.setVisibility(View.GONE);
            searchButton.setVisibility(View.GONE);
            searchContainer.setVisibility(View.VISIBLE);
            Animation slideInRight = AnimationUtils.loadAnimation(this, R.anim.slide_in_right);
            searchContainer.startAnimation(slideInRight);
            searchView.requestFocus();
        });

        closeSearchButton.setOnClickListener(v -> closeSearch());

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                applyFilters();
                return true;
            }
        });

        searchView.setOnCloseListener(() -> {
            closeSearch();
            return true;
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (findViewById(R.id.search_container).getVisibility() == View.VISIBLE) {
                    closeSearch();
                } else {
                    finish();
                }
            }
        });

        // Set "All" as the default selected filter
        updateFilterButtonSelection(allButton);
    }

    private void checkEmptyState() {
        boolean showEmptyView = transactionAdapter.getItemCount() == 0 &&
                                 ("today".equals(activeDateFilter) || "week".equals(activeDateFilter));

        if (showEmptyView) {
            if ("today".equals(activeDateFilter)) {
                noTransactionsText.setText("No transaction history for today");
            } else { // "week"
                noTransactionsText.setText("No transaction history for this week");
            }
            noTransactionsText.setVisibility(View.VISIBLE);
            Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
            noTransactionsText.startAnimation(fadeIn);
            transactionsRecyclerView.setVisibility(View.GONE);
        } else {
            noTransactionsText.setVisibility(View.GONE);
            transactionsRecyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void toggleFilterOptions() {
        if (filterOptionsContainer.getVisibility() == View.VISIBLE || (filterOptionsContainer.getAnimation() != null && !filterOptionsContainer.getAnimation().hasEnded())) {
            return;
        }

        Animation animation = AnimationUtils.loadAnimation(this, R.anim.slide_in_down);
        animation.setAnimationListener(new Animation.AnimationListener() {
            @Override
            public void onAnimationStart(Animation animation) {
                filterOptionsContainer.setVisibility(View.VISIBLE);
            }

            @Override
            public void onAnimationEnd(Animation animation) {
            }

            @Override
            public void onAnimationRepeat(Animation animation) {
            }
        });
        filterOptionsContainer.startAnimation(animation);
    }

    private void closeSearch() {
        searchView.setQuery("", false);
        View searchContainer = findViewById(R.id.search_container);
        searchView.clearFocus();
        searchContainer.setVisibility(View.GONE);

        titleText.setAlpha(0f);
        titleText.setVisibility(View.VISIBLE);
        titleText.animate().alpha(1f).setDuration(200).start();

        searchButton.setAlpha(0f);
        searchButton.setVisibility(View.VISIBLE);
        searchButton.animate().alpha(1f).setDuration(200).start();

        applyFilters();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (selectedButton != null && selectedButton.getId() == R.id.summary_button) {
            updateButtonSelection(null);
            if (transactionAdapter != null) {
                loadAllTransactions();
                transactionsRecyclerView.getAdapter().notifyDataSetChanged();
            }
        }
    }

    private void updateFilterButtonSelection(View button) {
        // Reset all buttons to their default state
        allButton.setPaintFlags(allButton.getPaintFlags() & (~Paint.UNDERLINE_TEXT_FLAG));
        allButton.setTypeface(null, Typeface.NORMAL);
        todayButton.setPaintFlags(todayButton.getPaintFlags() & (~Paint.UNDERLINE_TEXT_FLAG));
        todayButton.setTypeface(null, Typeface.NORMAL);
        weekButton.setPaintFlags(weekButton.getPaintFlags() & (~Paint.UNDERLINE_TEXT_FLAG));
        weekButton.setTypeface(null, Typeface.NORMAL);
        monthButton.setPaintFlags(monthButton.getPaintFlags() & (~Paint.UNDERLINE_TEXT_FLAG));
        monthButton.setTypeface(null, Typeface.NORMAL);

        // Underline and bold the selected button
        if (button instanceof Button) {
            ((Button) button).setPaintFlags(((Button) button).getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
            ((Button) button).setTypeface(null, Typeface.BOLD);
        }

        selectedFilterButton = button;
    }

    private void updateButtonSelection(MaterialButton button) {
        if (selectedButton != null) {
            selectedButton.setStrokeWidth(0);
            selectedButton.setTypeface(null, Typeface.NORMAL);
        }
        incomeButton.setTypeface(null, Typeface.NORMAL);
        expenseButton.setTypeface(null, Typeface.NORMAL);
        summaryButton.setTypeface(null, Typeface.NORMAL);

        if (button != null) {
            int strokeWidth = (int) (2 * getResources().getDisplayMetrics().density);
            button.setStrokeWidth(strokeWidth);
            button.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#0052D4")));
            button.setTypeface(null, Typeface.BOLD);
        }

        selectedButton = button;
    }

    private void flipCard() {
        if (isAnimating) return;

        isAnimating = true;

        if (isFront) {
            rightOut.setTarget(cardFront);
            leftIn.setTarget(cardBack);
            rightOut.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    cardFront.setVisibility(View.GONE);
                    isFront = false;
                    isAnimating = false;
                }
            });
            cardBack.setVisibility(View.VISIBLE);
            rightOut.start();
            leftIn.start();
        } else {
            leftOut.setTarget(cardBack);
            rightIn.setTarget(cardFront);
            leftOut.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    cardBack.setVisibility(View.GONE);
                    isFront = true;
                    isAnimating = false;
                    applyFilters();
                }
            });
            cardFront.setVisibility(View.VISIBLE);
            leftOut.start();
            rightIn.start();
        }
    }

    private void loadAllTransactions() {
        currentFilter = FilterState.ALL;
        activeDateFilter = "all";
        if (searchView != null && searchView.getQuery().length() > 0) {
            searchView.setQuery("", false);
        }
        updateButtonSelection(null);
        updateFilterButtonSelection(allButton);
        if (filterOptionsContainer.getVisibility() == View.VISIBLE) {
            filterOptionsContainer.setVisibility(View.GONE);
        }
        applyFilters();
    }

    private void filterTransactions(boolean isIncome) {
        currentFilter = isIncome ? FilterState.INCOME : FilterState.EXPENSE;
        applyFilters();
    }

    private void applyFilters() {
        if (transactions != null) {
            transactions.removeChangeListener(realmChangeListener);
        }

        RealmQuery<Transaction> query = realm.where(Transaction.class);

        // Date filter
        if (!"all".equals(activeDateFilter)) {
            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, 23);
            calendar.set(Calendar.MINUTE, 59);
            calendar.set(Calendar.SECOND, 59);
            long endTime = calendar.getTimeInMillis();

            switch (activeDateFilter) {
                case "today":
                    calendar.set(Calendar.HOUR_OF_DAY, 0);
                    calendar.set(Calendar.MINUTE, 0);
                    calendar.set(Calendar.SECOND, 0);
                    break;
                case "week":
                    calendar.set(Calendar.DAY_OF_WEEK, calendar.getFirstDayOfWeek());
                    calendar.set(Calendar.HOUR_OF_DAY, 0);
                    calendar.set(Calendar.MINUTE, 0);
                    calendar.set(Calendar.SECOND, 0);
                    break;
                case "month":
                    calendar.set(Calendar.DAY_OF_MONTH, 1);
                    calendar.set(Calendar.HOUR_OF_DAY, 0);
                    calendar.set(Calendar.MINUTE, 0);
                    calendar.set(Calendar.SECOND, 0);
                    break;
            }
            long startTime = calendar.getTimeInMillis();
            query.between("timestamp", startTime, endTime);
        }

        // Income/Expense filter
        if (currentFilter == FilterState.INCOME) {
            query.equalTo("isIncome", true);
        } else if (currentFilter == FilterState.EXPENSE) {
            query.equalTo("isIncome", false);
        }

        // Search filter
        if (searchView != null) {
            String searchQuery = searchView.getQuery().toString();
            if (searchQuery != null && !searchQuery.isEmpty()) {
                query.contains("title", searchQuery, Case.INSENSITIVE);
            }
        }

        transactions = query.sort(new String[]{"isPinned", "timestamp"}, new Sort[]{Sort.DESCENDING, Sort.DESCENDING})
                .findAllAsync();
        transactions.addChangeListener(realmChangeListener);
    }

    private void updateBalance() {
        updateBalance(true);
    }

    private void updateBalance(boolean withAnimation) {
        double newBalance = 0.0;
        String label = "Balance";

        if (transactions == null || !transactions.isValid()) {
            return; 
        }

        switch (currentFilter) {
            case ALL:
                double totalIncome = transactions.where().equalTo("isIncome", true).sum("amount").doubleValue();
                double totalExpense = transactions.where().equalTo("isIncome", false).sum("amount").doubleValue();
                newBalance = totalIncome - totalExpense;
                label = "Balance";
                break;
            case INCOME:
                newBalance = transactions.sum("amount").doubleValue();
                label = "Total Income";
                break;
            case EXPENSE:
                newBalance = transactions.sum("amount").doubleValue();
                label = "Total Expense";
                break;
        }

        animateBalanceChange(currentBalance, newBalance, withAnimation);
        currentBalance = newBalance;
        bankLabel.setText(label);
    }

    private void animateBalanceChange(double startValue, double endValue, boolean withAnimation) {
        if (balanceAnimator != null && balanceAnimator.isRunning()) {
            balanceAnimator.cancel();
        }

        if (withAnimation) {
            balanceAnimator = ValueAnimator.ofInt((int) startValue, (int) endValue);
            balanceAnimator.setDuration(1000);
            balanceAnimator.addUpdateListener(animation -> {
                balanceAmount.setText(String.format(Locale.getDefault(), "BDT %d", animation.getAnimatedValue()));
            });
            balanceAnimator.start();
        } else {
            balanceAmount.setText(String.format(Locale.getDefault(), "BDT %d", (int) endValue));
        }
    }

    @Override
    public void onTransactionClick(Transaction transaction) {
        Intent intent = new Intent(this, EditTransactionActivity.class);
        intent.putExtra("TRANSACTION_ID", transaction.getId());
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        startActivity(intent);
    }

    @Override
    public void onDelete(Transaction transaction) {
        String transactionId = transaction.getId();
        realm.executeTransactionAsync(r -> {
            Transaction toDelete = r.where(Transaction.class).equalTo("id", transactionId).findFirst();
            if (toDelete != null) {
                toDelete.deleteFromRealm();
            }
        });
    }

    @Override
    public void onPin(Transaction transaction) {
        String transactionId = transaction.getId();
        realm.executeTransactionAsync(r -> {
            Transaction transactionToPin = r.where(Transaction.class).equalTo("id", transactionId).findFirst();
            if (transactionToPin != null) {
                transactionToPin.setPinned(!transactionToPin.isPinned());
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (transactions != null) {
            transactions.removeChangeListener(realmChangeListener);
        }
        if (realm != null && !realm.isClosed()) {
            realm.close();
        }
    }
}
