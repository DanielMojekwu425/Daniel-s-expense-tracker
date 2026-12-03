CREATE OR REPLACE FUNCTION seed_default_user_data(p_user_id BIGINT)
RETURNS VOID AS $$
BEGIN
  INSERT INTO categories (user_id, name, type)
  VALUES
    (p_user_id, 'Salary', 'income'),
    (p_user_id, 'Freelance', 'income'),
    (p_user_id, 'Business', 'income'),
    (p_user_id, 'Investments', 'income'),
    (p_user_id, 'Gifts & Refunds', 'income'),
    (p_user_id, 'Other Income', 'income'),
    (p_user_id, 'Food & Dining', 'expense'),
    (p_user_id, 'Transport', 'expense'),
    (p_user_id, 'Data & Airtime', 'expense'),
    (p_user_id, 'Business', 'expense'),
    (p_user_id, 'Rent & Housing', 'expense'),
    (p_user_id, 'Utilities', 'expense'),
    (p_user_id, 'Healthcare', 'expense'),
    (p_user_id, 'Shopping', 'expense'),
    (p_user_id, 'Entertainment', 'expense'),
    (p_user_id, 'Education', 'expense'),
    (p_user_id, 'Other Expense', 'expense')
  ON CONFLICT (user_id, name, type) DO NOTHING;

  INSERT INTO accounts (user_id, name, type, currency, opening_balance)
  VALUES
    (p_user_id, 'Cash', 'cash', 'NGN', 0),
    (p_user_id, 'Bank Account', 'bank', 'NGN', 0),
    (p_user_id, 'Mobile Money', 'mobile_money', 'NGN', 0)
  ON CONFLICT (user_id, name) DO NOTHING;
END;
$$ LANGUAGE plpgsql;
