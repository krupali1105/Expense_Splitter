package com.example.expensetracker.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.expensetracker.models.Expense;
import com.example.expensetracker.models.Group;
import com.example.expensetracker.models.Member;
import com.example.expensetracker.models.Settlement;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String TAG = "DatabaseHelper";
    private static final String DATABASE_NAME = "expense_tracker.db";
    private static final int DATABASE_VERSION = 4;

    // Utility method to round values to 2 decimal places
    private double roundToTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    // Table names
    private static final String TABLE_GROUPS = "groups";
    private static final String TABLE_EXPENSES = "expenses";
    private static final String TABLE_MEMBERS = "members";
    private static final String TABLE_SETTLEMENTS = "settlements";

    // Groups table columns
    private static final String COLUMN_GROUP_ID = "group_id";
    private static final String COLUMN_GROUP_NAME = "group_name";
    private static final String COLUMN_GROUP_DESCRIPTION = "description";
    private static final String COLUMN_CREATED_DATE = "created_date";

    // Expenses table columns
    private static final String COLUMN_EXPENSE_ID = "expense_id";
    private static final String COLUMN_EXPENSE_NAME = "expense_name";
    private static final String COLUMN_AMOUNT = "amount";
    private static final String COLUMN_PAYER = "payer";
    private static final String COLUMN_PARTICIPANTS = "participants";
    private static final String COLUMN_DATE = "date";
    private static final String COLUMN_DESCRIPTION = "description";
    private static final String COLUMN_CATEGORY = "category";
    private static final String COLUMN_PARTICIPANT_AMOUNTS = "participant_amounts";
    private static final String COLUMN_LOCATION = "location";
    private static final String COLUMN_LATITUDE = "latitude";
    private static final String COLUMN_LONGITUDE = "longitude";

    // Members table columns
    private static final String COLUMN_MEMBER_ID = "member_id";
    private static final String COLUMN_MEMBER_NAME = "member_name";
    private static final String COLUMN_EMAIL = "email";
    private static final String COLUMN_PHONE_NUMBER = "phone_number";
    private static final String COLUMN_TOTAL_OWED = "total_owed";
    private static final String COLUMN_TOTAL_OWING = "total_owing";
    private static final String COLUMN_BALANCE = "balance";

    // Settlements table columns
    private static final String COLUMN_SETTLEMENT_ID = "settlement_id";
    private static final String COLUMN_FROM_MEMBER = "from_member";
    private static final String COLUMN_TO_MEMBER = "to_member";
    private static final String COLUMN_FROM_MEMBER_ID = "from_member_id";
    private static final String COLUMN_TO_MEMBER_ID = "to_member_id";
    private static final String COLUMN_SETTLEMENT_AMOUNT = "settlement_amount";
    private static final String COLUMN_IS_SETTLED = "is_settled";
    private static final String COLUMN_SETTLEMENT_DATE = "settlement_date";

    // Create table statements
    private static final String CREATE_TABLE_GROUPS = "CREATE TABLE " + TABLE_GROUPS + "("
            + COLUMN_GROUP_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_GROUP_NAME + " TEXT NOT NULL,"
            + COLUMN_GROUP_DESCRIPTION + " TEXT,"
            + COLUMN_CREATED_DATE + " TEXT"
            + ")";

    private static final String CREATE_TABLE_EXPENSES = "CREATE TABLE " + TABLE_EXPENSES + "("
            + COLUMN_EXPENSE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_GROUP_ID + " INTEGER NOT NULL,"
            + COLUMN_EXPENSE_NAME + " TEXT NOT NULL,"
            + COLUMN_AMOUNT + " REAL NOT NULL,"
            + COLUMN_PAYER + " TEXT NOT NULL,"
            + COLUMN_PARTICIPANTS + " TEXT NOT NULL,"
            + COLUMN_PARTICIPANT_AMOUNTS + " TEXT,"
            + COLUMN_DATE + " TEXT NOT NULL,"
            + COLUMN_DESCRIPTION + " TEXT,"
            + COLUMN_CATEGORY + " TEXT,"
            + COLUMN_LOCATION + " TEXT,"
            + COLUMN_LATITUDE + " REAL,"
            + COLUMN_LONGITUDE + " REAL,"
            + "FOREIGN KEY(" + COLUMN_GROUP_ID + ") REFERENCES " + TABLE_GROUPS + "(" + COLUMN_GROUP_ID + ")"
            + ")";

    private static final String CREATE_TABLE_MEMBERS = "CREATE TABLE " + TABLE_MEMBERS + "("
            + COLUMN_MEMBER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_GROUP_ID + " INTEGER NOT NULL,"
            + COLUMN_MEMBER_NAME + " TEXT NOT NULL,"
            + COLUMN_EMAIL + " TEXT,"
            + COLUMN_PHONE_NUMBER + " TEXT,"
            + COLUMN_TOTAL_OWED + " REAL DEFAULT 0,"
            + COLUMN_TOTAL_OWING + " REAL DEFAULT 0,"
            + COLUMN_BALANCE + " REAL DEFAULT 0,"
            + "FOREIGN KEY(" + COLUMN_GROUP_ID + ") REFERENCES " + TABLE_GROUPS + "(" + COLUMN_GROUP_ID + ")"
            + ")";

    private static final String CREATE_TABLE_SETTLEMENTS = "CREATE TABLE " + TABLE_SETTLEMENTS + "("
            + COLUMN_SETTLEMENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_GROUP_ID + " INTEGER NOT NULL,"
            + COLUMN_FROM_MEMBER + " TEXT NOT NULL,"
            + COLUMN_TO_MEMBER + " TEXT NOT NULL,"
            + COLUMN_FROM_MEMBER_ID + " INTEGER NOT NULL,"
            + COLUMN_TO_MEMBER_ID + " INTEGER NOT NULL,"
            + COLUMN_SETTLEMENT_AMOUNT + " REAL NOT NULL,"
            + COLUMN_IS_SETTLED + " INTEGER DEFAULT 0,"
            + COLUMN_SETTLEMENT_DATE + " TEXT,"
            + "FOREIGN KEY(" + COLUMN_GROUP_ID + ") REFERENCES " + TABLE_GROUPS + "(" + COLUMN_GROUP_ID + ")"
            + ")";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_GROUPS);
        db.execSQL(CREATE_TABLE_EXPENSES);
        db.execSQL(CREATE_TABLE_MEMBERS);
        db.execSQL(CREATE_TABLE_SETTLEMENTS);
        Log.d(TAG, "Database tables created");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_EXPENSES + " ADD COLUMN " + COLUMN_PARTICIPANT_AMOUNTS + " TEXT");
            db.execSQL("ALTER TABLE " + TABLE_EXPENSES + " ADD COLUMN " + COLUMN_LOCATION + " TEXT");
            db.execSQL("ALTER TABLE " + TABLE_EXPENSES + " ADD COLUMN " + COLUMN_LATITUDE + " REAL");
            db.execSQL("ALTER TABLE " + TABLE_EXPENSES + " ADD COLUMN " + COLUMN_LONGITUDE + " REAL");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLE_MEMBERS + " ADD COLUMN " + COLUMN_PHONE_NUMBER + " TEXT");
        }
        if (oldVersion < 4) {
            db.execSQL(CREATE_TABLE_SETTLEMENTS);
        }
    }

    // Group CRUD operations
    public long addGroup(Group group) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_GROUP_NAME, group.getGroupName());
        values.put(COLUMN_GROUP_DESCRIPTION, group.getDescription());
        values.put(COLUMN_CREATED_DATE, group.getCreatedDate());

        long id = db.insert(TABLE_GROUPS, null, values);
        db.close();
        return id;
    }

    public List<Group> getAllGroups() {
        List<Group> groups = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_GROUPS + " ORDER BY " + COLUMN_CREATED_DATE + " DESC";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                Group group = new Group();
                group.setGroupId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
                group.setGroupName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GROUP_NAME)));
                group.setDescription(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GROUP_DESCRIPTION)));
                group.setCreatedDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CREATED_DATE)));

                double totalExpenses = getTotalExpensesForGroup(group.getGroupId());
                group.setTotalExpenses(totalExpenses);

                int memberCount = getMemberCountForGroup(group.getGroupId());
                group.setMemberCount(memberCount);

                groups.add(group);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return groups;
    }

    public Group getGroup(int groupId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_GROUPS, null, COLUMN_GROUP_ID + "=?",
                new String[] { String.valueOf(groupId) }, null, null, null);

        Group group = null;
        if (cursor.moveToFirst()) {
            group = new Group();
            group.setGroupId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
            group.setGroupName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GROUP_NAME)));
            group.setDescription(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GROUP_DESCRIPTION)));
            group.setCreatedDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CREATED_DATE)));
        }
        cursor.close();
        db.close();
        return group;
    }

    public boolean updateGroup(Group group) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_GROUP_NAME, group.getGroupName());
        values.put(COLUMN_GROUP_DESCRIPTION, group.getDescription());

        int result = db.update(TABLE_GROUPS, values, COLUMN_GROUP_ID + "=?",
                new String[] { String.valueOf(group.getGroupId()) });
        db.close();
        return result > 0;
    }

    public boolean deleteGroup(int groupId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_EXPENSES, COLUMN_GROUP_ID + "=?", new String[] { String.valueOf(groupId) });
        db.delete(TABLE_MEMBERS, COLUMN_GROUP_ID + "=?", new String[] { String.valueOf(groupId) });
        int result = db.delete(TABLE_GROUPS, COLUMN_GROUP_ID + "=?", new String[] { String.valueOf(groupId) });
        db.close();
        return result > 0;
    }

    // Expense CRUD operations
    public long addExpense(Expense expense) {
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(COLUMN_GROUP_ID, expense.getGroupId());
            values.put(COLUMN_EXPENSE_NAME, expense.getExpenseName());
            values.put(COLUMN_AMOUNT, expense.getAmount());
            values.put(COLUMN_PAYER, expense.getPayer());
            values.put(COLUMN_PARTICIPANTS, expense.getParticipants());
            values.put(COLUMN_PARTICIPANT_AMOUNTS, expense.getParticipantAmounts());
            values.put(COLUMN_DATE, expense.getDate());
            values.put(COLUMN_DESCRIPTION, expense.getDescription());
            values.put(COLUMN_CATEGORY, expense.getCategory());
            values.put(COLUMN_LOCATION, expense.getLocation());
            values.put(COLUMN_LATITUDE, expense.getLatitude());
            values.put(COLUMN_LONGITUDE, expense.getLongitude());

            long id = db.insert(TABLE_EXPENSES, null, values);
            db.close();

            recalculateAllBalancesForGroup(expense.getGroupId());
            return id;
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    public List<Expense> getExpensesForGroup(int groupId) {
        List<Expense> expenses = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_EXPENSES + " WHERE " + COLUMN_GROUP_ID + "=? ORDER BY "
                + COLUMN_DATE + " DESC";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, new String[] { String.valueOf(groupId) });

        if (cursor.moveToFirst()) {
            do {
                Expense expense = new Expense();
                expense.setExpenseId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_EXPENSE_ID)));
                expense.setGroupId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
                expense.setExpenseName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EXPENSE_NAME)));
                expense.setAmount(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_AMOUNT)));
                expense.setPayer(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PAYER)));
                expense.setParticipants(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PARTICIPANTS)));
                expense.setParticipantAmounts(
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PARTICIPANT_AMOUNTS)));
                expense.setDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE)));
                expense.setDescription(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION)));
                expense.setCategory(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY)));
                expense.setLocation(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_LOCATION)));
                expense.setLatitude(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_LATITUDE)));
                expense.setLongitude(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_LONGITUDE)));
                expenses.add(expense);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return expenses;
    }

    public Expense getExpenseById(int expenseId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_EXPENSES, null, COLUMN_EXPENSE_ID + "=?",
                new String[] { String.valueOf(expenseId) }, null, null, null);

        Expense expense = null;
        if (cursor.moveToFirst()) {
            expense = new Expense();
            expense.setExpenseId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_EXPENSE_ID)));
            expense.setGroupId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
            expense.setExpenseName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EXPENSE_NAME)));
            expense.setAmount(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_AMOUNT)));
            expense.setPayer(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PAYER)));
            expense.setParticipants(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PARTICIPANTS)));
            expense.setParticipantAmounts(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PARTICIPANT_AMOUNTS)));
            expense.setDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE)));
            expense.setDescription(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION)));
            expense.setCategory(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY)));
            expense.setLocation(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_LOCATION)));
            expense.setLatitude(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_LATITUDE)));
            expense.setLongitude(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_LONGITUDE)));
        }
        cursor.close();
        db.close();
        return expense;
    }

    public int updateExpense(Expense expense) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_EXPENSE_NAME, expense.getExpenseName());
        values.put(COLUMN_AMOUNT, expense.getAmount());
        values.put(COLUMN_PAYER, expense.getPayer());
        values.put(COLUMN_PARTICIPANTS, expense.getParticipants());
        values.put(COLUMN_PARTICIPANT_AMOUNTS, expense.getParticipantAmounts());
        values.put(COLUMN_DATE, expense.getDate());
        values.put(COLUMN_DESCRIPTION, expense.getDescription());
        values.put(COLUMN_CATEGORY, expense.getCategory());
        values.put(COLUMN_LOCATION, expense.getLocation());
        values.put(COLUMN_LATITUDE, expense.getLatitude());
        values.put(COLUMN_LONGITUDE, expense.getLongitude());

        int result = db.update(TABLE_EXPENSES, values, COLUMN_EXPENSE_ID + "=?",
                new String[] { String.valueOf(expense.getExpenseId()) });
        db.close();

        recalculateAllBalancesForGroup(expense.getGroupId());
        return result;
    }

    public void deleteExpense(int expenseId) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor cursor = db.query(TABLE_EXPENSES, new String[] { COLUMN_GROUP_ID }, COLUMN_EXPENSE_ID + "=?",
                new String[] { String.valueOf(expenseId) }, null, null, null);
        int groupId = -1;
        if (cursor.moveToFirst()) {
            groupId = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_GROUP_ID));
        }
        cursor.close();

        db.delete(TABLE_EXPENSES, COLUMN_EXPENSE_ID + "=?", new String[] { String.valueOf(expenseId) });
        db.close();

        if (groupId != -1) {
            recalculateAllBalancesForGroup(groupId);
        }
    }

    // Member CRUD operations
    public long addMember(Member member) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_GROUP_ID, member.getGroupId());
        values.put(COLUMN_MEMBER_NAME, member.getMemberName());
        values.put(COLUMN_EMAIL, member.getEmail());
        values.put(COLUMN_PHONE_NUMBER, member.getPhoneNumber());
        values.put(COLUMN_TOTAL_OWED, 0);
        values.put(COLUMN_TOTAL_OWING, 0);
        values.put(COLUMN_BALANCE, 0);

        long id = db.insert(TABLE_MEMBERS, null, values);
        db.close();
        return id;
    }

    public boolean updateMember(Member member) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_MEMBER_NAME, member.getMemberName());
        values.put(COLUMN_EMAIL, member.getEmail());
        values.put(COLUMN_PHONE_NUMBER, member.getPhoneNumber());

        int result = db.update(TABLE_MEMBERS, values, COLUMN_MEMBER_ID + "=?",
                new String[] { String.valueOf(member.getMemberId()) });
        db.close();
        return result > 0;
    }

    public boolean deleteMember(int memberId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int result = db.delete(TABLE_MEMBERS, COLUMN_MEMBER_ID + "=?", new String[] { String.valueOf(memberId) });
        db.close();
        return result > 0;
    }

    public List<Member> getMembersForGroup(int groupId) {
        List<Member> members = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_MEMBERS + " WHERE " + COLUMN_GROUP_ID + "=?";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, new String[] { String.valueOf(groupId) });

        if (cursor.moveToFirst()) {
            do {
                Member member = new Member();
                member.setMemberId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_MEMBER_ID)));
                member.setGroupId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_GROUP_ID)));
                member.setMemberName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MEMBER_NAME)));
                member.setEmail(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EMAIL)));
                member.setPhoneNumber(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PHONE_NUMBER)));
                member.setTotalOwed(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_TOTAL_OWED)));
                member.setTotalOwing(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_TOTAL_OWING)));
                member.setBalance(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_BALANCE)));
                members.add(member);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return members;
    }

    // Helper methods
    private double getTotalExpensesForGroup(int groupId) {
        String selectQuery = "SELECT SUM(" + COLUMN_AMOUNT + ") FROM " + TABLE_EXPENSES + " WHERE " + COLUMN_GROUP_ID
                + "=?";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, new String[] { String.valueOf(groupId) });
        double total = 0;
        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0);
        }
        cursor.close();
        db.close();
        return total;
    }

    private int getMemberCountForGroup(int groupId) {
        String selectQuery = "SELECT COUNT(*) FROM " + TABLE_MEMBERS + " WHERE " + COLUMN_GROUP_ID + "=?";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, new String[] { String.valueOf(groupId) });
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        db.close();
        return count;
    }

    public void recalculateAllBalancesForGroup(int groupId) {
        try {
            Log.d(TAG, "=== STARTING BALANCE RECALCULATION FOR GROUP " + groupId + " ===");
            SQLiteDatabase db = this.getWritableDatabase();

            ContentValues resetValues = new ContentValues();
            resetValues.put(COLUMN_TOTAL_OWED, 0);
            resetValues.put(COLUMN_TOTAL_OWING, 0);
            resetValues.put(COLUMN_BALANCE, 0);
            db.update(TABLE_MEMBERS, resetValues, COLUMN_GROUP_ID + "=?", new String[] { String.valueOf(groupId) });

            List<Expense> expenses = getExpensesForGroup(groupId);
            if (expenses == null || expenses.isEmpty()) {
                db.close();
                return;
            }

            for (Expense expense : expenses) {
                if (expense == null || expense.getParticipants() == null || expense.getParticipants().isEmpty()) {
                    continue;
                }

                String[] participants = expense.getParticipants().split(", ");
                String[] participantAmounts = null;

                if (expense.getParticipantAmounts() != null && !expense.getParticipantAmounts().isEmpty()) {
                    participantAmounts = expense.getParticipantAmounts().split(", ");
                }

                boolean isPayerParticipant = false;
                double payerShare = 0;

                for (int i = 0; i < participants.length; i++) {
                    String participant = participants[i].trim();
                    if (participant.isEmpty()) continue;

                    double share;
                    if (participantAmounts != null && i < participantAmounts.length) {
                        try {
                            share = Double.parseDouble(participantAmounts[i].trim());
                        } catch (NumberFormatException e) {
                            share = expense.getAmount() / participants.length;
                        }
                    } else {
                        share = expense.getAmount() / participants.length;
                    }

                    if (participant.equals(expense.getPayer())) {
                        isPayerParticipant = true;
                        payerShare += share;
                    } else {
                        updateMemberBalanceValues(db, groupId, participant, 0, share); // They owe OTHERS
                    }
                }

                if (isPayerParticipant) {
                    double payerGetsBack = expense.getAmount() - payerShare;
                    updateMemberBalanceValues(db, groupId, expense.getPayer(), payerGetsBack, 0); // Owed TO them
                } else {
                    updateMemberBalanceValues(db, groupId, expense.getPayer(), expense.getAmount(), 0); // Owed TO them
                }
            }

            // Calculate final balances
            Cursor balanceCursor = db.query(TABLE_MEMBERS,
                    new String[] { COLUMN_MEMBER_ID, COLUMN_TOTAL_OWED, COLUMN_TOTAL_OWING },
                    COLUMN_GROUP_ID + "=?", new String[] { String.valueOf(groupId) }, null, null, null);

            while (balanceCursor.moveToNext()) {
                int memberId = balanceCursor.getInt(0);
                double totalOwed = balanceCursor.getDouble(1); // What is owed TO them
                double totalOwing = balanceCursor.getDouble(2); // What they owe OTHERS
                double balance = roundToTwoDecimals(totalOwing - totalOwed); // Positive if they owe, negative if they get back

                ContentValues balanceValues = new ContentValues();
                balanceValues.put(COLUMN_BALANCE, balance);
                db.update(TABLE_MEMBERS, balanceValues, COLUMN_MEMBER_ID + "=?",
                        new String[] { String.valueOf(memberId) });
            }
            balanceCursor.close();
            db.close();
        } catch (Exception e) {
            Log.e(TAG, "Error in balance recalculation: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void updateMemberBalanceValues(SQLiteDatabase db, int groupId, String name, double addOwed, double addOwing) {
        Cursor cursor = db.query(TABLE_MEMBERS, new String[] { COLUMN_MEMBER_ID, COLUMN_TOTAL_OWED, COLUMN_TOTAL_OWING },
                COLUMN_GROUP_ID + "=? AND LOWER(TRIM(" + COLUMN_MEMBER_NAME + ")) = LOWER(TRIM(?))",
                new String[] { String.valueOf(groupId), name }, null, null, null);

        if (cursor.moveToFirst()) {
            int id = cursor.getInt(0);
            double currentOwed = cursor.getDouble(1);
            double currentOwing = cursor.getDouble(2);

            ContentValues values = new ContentValues();
            values.put(COLUMN_TOTAL_OWED, roundToTwoDecimals(currentOwed + addOwed));
            values.put(COLUMN_TOTAL_OWING, roundToTwoDecimals(currentOwing + addOwing));
            db.update(TABLE_MEMBERS, values, COLUMN_MEMBER_ID + "=?", new String[] { String.valueOf(id) });
        }
        cursor.close();
    }

    public void clearAllData() {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.delete(TABLE_EXPENSES, null, null);
            db.delete(TABLE_MEMBERS, null, null);
            db.delete(TABLE_GROUPS, null, null);
            db.delete(TABLE_SETTLEMENTS, null, null);
        } catch (Exception e) {
            Log.e(TAG, "Error clearing data: " + e.getMessage());
        } finally {
            db.close();
        }
    }

    public long addSettlement(Settlement settlement, int groupId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_GROUP_ID, groupId);
        values.put(COLUMN_FROM_MEMBER, settlement.getFromMember());
        values.put(COLUMN_TO_MEMBER, settlement.getToMember());
        values.put(COLUMN_FROM_MEMBER_ID, settlement.getFromMemberId());
        values.put(COLUMN_TO_MEMBER_ID, settlement.getToMemberId());
        values.put(COLUMN_SETTLEMENT_AMOUNT, settlement.getAmount());
        values.put(COLUMN_IS_SETTLED, settlement.isSettled() ? 1 : 0);
        long result = db.insert(TABLE_SETTLEMENTS, null, values);
        db.close();
        return result;
    }

    public List<Settlement> getSettlementsForGroup(int groupId) {
        List<Settlement> settlements = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_SETTLEMENTS, null, COLUMN_GROUP_ID + "=?",
                new String[] { String.valueOf(groupId) }, null, null, null);

        if (cursor.moveToFirst()) {
            do {
                Settlement s = new Settlement();
                s.setFromMember(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_FROM_MEMBER)));
                s.setToMember(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TO_MEMBER)));
                s.setAmount(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_SETTLEMENT_AMOUNT)));
                s.setSettled(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_SETTLED)) == 1);
                settlements.add(s);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return settlements;
    }

    public boolean updateSettlementStatus(int groupId, String from, String to, double amount, boolean settled) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_IS_SETTLED, settled ? 1 : 0);
        int result = db.update(TABLE_SETTLEMENTS, values, COLUMN_GROUP_ID + "=? AND " + COLUMN_FROM_MEMBER + "=? AND " + COLUMN_TO_MEMBER + "=?",
                new String[] { String.valueOf(groupId), from, to });
        db.close();
        return result > 0;
    }

    public void clearUnsettledSettlementsForGroup(int groupId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_SETTLEMENTS, COLUMN_GROUP_ID + "=? AND " + COLUMN_IS_SETTLED + "=0", new String[] { String.valueOf(groupId) });
        db.close();
    }
}
