package com.example.cashflow;

import androidx.recyclerview.widget.DiffUtil;
import com.example.cashflow.model.Transaction;
import java.util.List;
import java.util.Objects;

public class TransactionDiffCallback extends DiffUtil.Callback {

    private final List<Transaction> oldList;
    private final List<Transaction> newList;

    public TransactionDiffCallback(List<Transaction> oldList, List<Transaction> newList) {
        this.oldList = oldList;
        this.newList = newList;
    }

    @Override
    public int getOldListSize() {
        return oldList != null ? oldList.size() : 0;
    }

    @Override
    public int getNewListSize() {
        return newList != null ? newList.size() : 0;
    }

    @Override
    public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
        return oldList.get(oldItemPosition).getId().equals(newList.get(newItemPosition).getId());
    }

    @Override
    public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        Transaction oldItem = oldList.get(oldItemPosition);
        Transaction newItem = newList.get(newItemPosition);

        return Objects.equals(oldItem.getTitle(), newItem.getTitle()) &&
                oldItem.getAmount() == newItem.getAmount() &&
                oldItem.getTimestamp() == newItem.getTimestamp() &&
                oldItem.isIncome() == newItem.isIncome() &&
                oldItem.isPinned() == newItem.isPinned();
    }
}
