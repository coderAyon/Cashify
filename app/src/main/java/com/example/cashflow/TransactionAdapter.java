package com.example.cashflow;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.AnimationUtils;
import android.view.animation.TranslateAnimation;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cashflow.model.Transaction;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    private List<Transaction> transactions;
    private OnTransactionClickListener clickListener;
    private OnTransactionDeleteListener deleteListener;
    private OnTransactionPinListener pinListener;
    private int lastPosition = -1;

    public TransactionAdapter(List<Transaction> transactions, OnTransactionClickListener clickListener, OnTransactionDeleteListener deleteListener, OnTransactionPinListener pinListener) {
        this.transactions = transactions;
        this.clickListener = clickListener;
        this.deleteListener = deleteListener;
        this.pinListener = pinListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.transaction_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaction transaction = transactions.get(position);
        holder.bind(transaction);

        setAnimation(holder.itemView, position);
    }

    private void setAnimation(View viewToAnimate, int position) {
        // Clear previous animation to prevent issues with recycled views
        viewToAnimate.clearAnimation();
        
        // Only animate items that are new (scrolling down)
        if (position > lastPosition) {
            // Create a slide in from left animation
            Animation animation = new TranslateAnimation(
                Animation.RELATIVE_TO_SELF, -1.0f,  // fromXDelta (start from left of screen)
                Animation.RELATIVE_TO_SELF, 0.0f,   // toXDelta (end at original position)
                Animation.RELATIVE_TO_SELF, 0.0f,   // fromYDelta
                Animation.RELATIVE_TO_SELF, 0.0f    // toYDelta
            );
            
            // Set animation duration (increased for a smoother effect)
            animation.setDuration(500);
            
            // Add some delay based on position for a staggered effect
            animation.setStartOffset(position * 70);
            
            // Add an interpolator for a more natural feel
            animation.setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
            
            // Start the animation
            viewToAnimate.startAnimation(animation);
            
            // Update the last position
            lastPosition = position;
        }
    }


    @Override
    public int getItemCount() {
        return transactions.size();
    }

    public void updateData(List<Transaction> newTransactions) {
        // Create a new list to avoid reference issues
        List<Transaction> updatedList = new ArrayList<>(newTransactions);
        
        // Calculate the differences between old and new lists
        int oldSize = this.transactions.size();
        int newSize = updatedList.size();
        
        // Update the data
        this.transactions = updatedList;
        
        // Reset lastPosition to -1 to ensure animations play for new items
        lastPosition = -1;
        
        // Notify the adapter about the data change
        if (oldSize == newSize) {
            // If sizes are the same, just update the items
            notifyItemRangeChanged(0, newSize);
        } else if (oldSize < newSize) {
            // If new items were added
            notifyItemRangeChanged(0, oldSize);
            notifyItemRangeInserted(oldSize, newSize - oldSize);
        } else {
            // If items were removed
            notifyItemRangeChanged(0, newSize);
            notifyItemRangeRemoved(newSize, oldSize - newSize);
        }
    }

    public interface OnTransactionClickListener {
        void onTransactionClick(Transaction transaction);
    }

    public interface OnTransactionDeleteListener {
        void onDelete(Transaction transaction);
    }

    public interface OnTransactionPinListener {
        void onPin(Transaction transaction);
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        private TextView titleTextView;
        private TextView amountTextView;
        private TextView dateTextView;
        private ImageView iconImageView;
        private ImageButton optionsMenu;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.transaction_title);
            amountTextView = itemView.findViewById(R.id.transaction_amount);
            dateTextView = itemView.findViewById(R.id.transaction_date);
            iconImageView = itemView.findViewById(R.id.transaction_icon);
            optionsMenu = itemView.findViewById(R.id.options_menu);
        }

        public void bind(final Transaction transaction) {
            titleTextView.setText(transaction.getTitle());
            // Set text style based on pinned state
            if (transaction.isPinned()) {
                titleTextView.setTextSize(18); // Larger text size for pinned items
                titleTextView.setTypeface(null, android.graphics.Typeface.BOLD); // Bold text for pinned items
            } else {
                titleTextView.setTextSize(16); // Default text size
                titleTextView.setTypeface(null, android.graphics.Typeface.NORMAL); // Normal text weight
            }
            
            String amount = String.format(Locale.getDefault(), "BDT %d", (int) transaction.getAmount());
            amountTextView.setText(amount);

            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            String dateString = sdf.format(transaction.getTimestamp());
            dateTextView.setText(dateString);

            if (transaction.isIncome()) {
                iconImageView.setImageResource(R.drawable.i1);
                amountTextView.setTextColor(itemView.getContext().getResources().getColor(android.R.color.holo_green_dark));
            } else {
                iconImageView.setImageResource(R.drawable.i2);
                amountTextView.setTextColor(itemView.getContext().getResources().getColor(android.R.color.holo_red_dark));
            }

            itemView.setOnClickListener(v -> clickListener.onTransactionClick(transaction));

            optionsMenu.setOnClickListener(v -> {
                PopupMenu popup = new PopupMenu(v.getContext(), v);
                popup.getMenuInflater().inflate(R.menu.transaction_menu, popup.getMenu());
                popup.getMenu().findItem(R.id.action_pin).setTitle(transaction.isPinned() ? "Unpin" : "Pin");

                popup.setOnMenuItemClickListener(item -> {
                    int itemId = item.getItemId();
                    if (itemId == R.id.action_pin) {
                        pinListener.onPin(transaction);
                        return true;
                    } else if (itemId == R.id.action_delete) {
                        deleteListener.onDelete(transaction);
                        return true;
                    }
                    return false;
                });
                popup.show();
            });
        }
    }
}
