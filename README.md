# PocketWize

## Assignment Information

**Module:** Programming 3C  
**Module Code:** PROG7313  
**Assessment:** POE Part 3 Summative Assessment  

---

- **Github Link:** https://github.com/EMGPRS/part3-final-poe-ST10453511-Moe.git
- **YouTube Video:** https://youtu.be/T8Y-QxlG1JI?si=b9FpcXR4DlbvjeI1

---

## Group Members

- **ST10450571** — Erin Sarjoo — Group 2
- **ST10453511** — Moegammad Alexander — Group 2
- **ST10438433** — Caleb Forbes — Group 1
- **ST10367702** — Keeran Perumel — Group 3

---

## Purpose of the App

PocketWize is a personal budgeting and expense tracking Android application. The purpose of the app is to help users manage their money more effectively by recording expenses, organising spending into categories, setting budget goals, and viewing spending reports.

The app is designed to support users who want to understand where their money is going and make better financial decisions. PocketWize allows users to create categories, add expenses, set monthly budgets, set category limits, and view spending summaries. The app also includes visual reporting features to help users compare their spending against their financial goals.

For Part 3, the app was improved by adding Firebase Authentication and Firebase Realtime Database so that user accounts and app data are stored online. This means the app no longer depends on the local RoomDB database from Part 2.

---

## Design Considerations

The design of PocketWize focuses on simplicity, consistency, and ease of use. Since the app is intended for budgeting and expense tracking, the interface was designed to make financial information easy to understand.

### Consistent Visual Style

The app uses a consistent colour theme across all pages. The main colours are teal, dark blue, light background colours, and rounded cards. This gives the app a clean and polished appearance.

The same design style is used across the dashboard, category page, expense page, budget pages, calculator, and report page. This makes the app feel consistent and professional.

### Clear Navigation

The dashboard acts as the main navigation page. It includes quick action buttons that allow the user to move to the main parts of the app easily.

The dashboard includes buttons for:

- Create Category
- Add Expense Entry
- Set Monthly Budget
- Set Category Limit
- Calculator
- View Reports
- Log Out

This makes the app easy to use because the user can access all major features from one central place.

### Dashboard Simplicity

The dashboard was designed to show useful information without becoming too crowded. It includes the Monthly Summary Card and Remaining Balance Per Category Card so that users can quickly understand their spending without opening the full report page.

The dashboard only shows summary information, while the report page contains more detailed information such as graphs, category totals, and individual expense records.

### User-Friendly Forms

Input pages such as Add Expense, Category Limit, and Monthly Budget use large buttons, clear headings, and rounded cards. This makes the app easier to use on a mobile phone.

The forms use clear labels and hints so that users understand what information they need to enter.

### Visual Feedback

The app uses visual elements such as cards, graph bars, goal lines, progress bars, and highlighted amounts to help users understand their spending quickly.

For example, the report page includes a visual progress section that shows whether the user is below, within, or above their maximum spending goal.

---

## Own Feature Implementations

The rubric requires two own feature implementations. PocketWize includes four added functions, grouped into two main own feature implementations.

---

## Own Feature Implementation 1: Dashboard Spending Insights

This implementation improves the Home/Dashboard page by giving the user a quick summary of their monthly spending without needing to open the full reports page.

This implementation includes:

1. Monthly Summary Card
2. Remaining Balance Per Category

---

### 1. Monthly Summary Card

The Monthly Summary Card was added to the Home/Dashboard page. This feature gives the user a quick overview of their current month’s spending.

The card displays:

```text
This Month: 2026-06
Total Spent: R2250.00
Expenses Logged: 4
Top Category: Food
```

#### Purpose of the Feature

The purpose of the Monthly Summary Card is to make the dashboard more useful by showing important spending information as soon as the user logs in. Instead of needing to go to the report page, the user can immediately see how much they have spent during the current month.

#### How the Feature Works

The app checks the current month and retrieves the user’s expenses for that month. It then calculates:

- Total amount spent
- Number of expenses logged
- Top spending category

#### Benefit to the User

This feature helps users quickly understand their spending behaviour for the month. It gives them a simple summary that supports better budgeting decisions.

---

### 2. Remaining Balance Per Category

The Remaining Balance Per Category feature was also added to the Home/Dashboard page. This feature shows how much money the user still has available in each saved category limit.

Example:

```text
Food budget: R1250.00
Spent: R1250.00
Remaining: R0.00

Groceries budget: R1200.00
Spent: R1000.00
Remaining: R200.00
```

#### Purpose of the Feature

The purpose of this feature is to help users track their category spending more clearly. Instead of only seeing how much they have spent, users can also see how much money is still available in each category.

#### How the Feature Works

The app compares the user’s saved category limit with the amount already spent in that category for the current month.

The calculation used is:

```text
Remaining Balance = Category Limit - Amount Spent
```

If the user spends more than the category limit, the app shows that the user is over budget for that category.

#### Benefit to the User

This feature helps users manage spending during the month. It allows them to see which categories still have money available and which categories may need more careful spending.

---

## Own Feature Implementation 2: Budget Control and Quick Calculation Tools

This implementation adds tools that help users plan and manage their budget more effectively.

This implementation includes:

1. Set Category Limit
2. Calculator

---

### 3. Set Category Limit

The Set Category Limit feature allows users to create a monthly spending limit for a specific category.

For example, a user can set:

```text
Food limit: R1250.00
Groceries limit: R1200.00
Transport limit: R800.00
```

#### Purpose of the Feature

The purpose of this feature is to give users more control over their spending. A normal monthly budget gives an overall limit, but category limits allow users to control how much they spend in each area.

#### How the Feature Works

The user selects:

- A month
- A category
- A limit amount

The app then saves this category limit. The saved limit is used by the dashboard to calculate the Remaining Balance Per Category.

The Set Category Limit page allows users to:

- Add category limits
- View saved category limits
- Edit category limits
- Delete category limits

This feature works directly with the dashboard's Remaining Balance Per Category card, because the saved category limits are used to calculate how much money remains for each category.

#### Benefit to the User

This feature helps users budget more accurately. For example, a user may want to spend only a certain amount on food, groceries, or transport. By setting category limits, the user can track each area of spending separately.

---

### 4. Calculator

A Calculator quick action was added to the Home/Dashboard page as an extra convenience feature. This is a normal calculator that users can use to quickly add, subtract, multiply, divide, and calculate percentages.

The calculator includes:

- Number buttons
- Addition
- Subtraction
- Multiplication
- Division
- Percentage
- Clear button
- Backspace button
- Equals button

Example calculations:

```text
500 + 250 = 750
1200 ÷ 4 = 300
250 × 3 = 750
```

#### Purpose of the Feature

The purpose of the Calculator feature is to let users calculate amounts directly inside PocketWize without needing to leave the app.

#### How the Feature Works

The user opens the calculator from the dashboard and enters numbers using the calculator buttons. The app then performs the selected calculation and displays the result.

#### Benefit to the User

This feature is useful when users want to quickly calculate expense totals, split costs, or check amounts before adding an expense. It improves convenience because the user can do quick calculations inside the app.

---

## Utilisation of GitHub

GitHub was used as the version control platform for the PocketWize project. The project files were pushed to a GitHub repository so that the code could be stored, tracked, and submitted.

GitHub was useful for the following reasons:

- It provided an online backup of the project.
- It allowed changes to the code to be committed and tracked.
- It made it easier to submit the project through a repository link.
- It allowed the project history to show development progress.
- It supported collaboration because contributors can be added to the repository if needed.

During development, GitHub was used to keep the project updated as new features were added. Important updates such as Firebase implementation, category limits, dashboard improvements, report improvements, and calculator implementation were committed to the repository.

---

## Utilisation of GitHub Actions

GitHub Actions was used to support automated testing and continuous integration for the Android project.

The purpose of GitHub Actions in this project is to automatically check the project when code is pushed to GitHub. This helps confirm that the project can build and that the unit tests can run successfully.

The GitHub Actions workflow helps with:

- Running automated checks
- Running unit tests
- Confirming that the project builds
- Detecting problems early after code changes
- Improving the reliability of the submitted project

Unit tests were included to test important app logic such as:

- Expense amount validation
- Username validation
- Firebase password validation
- Report total calculations
- Monthly summary calculations
- Remaining balance calculations
- Goal progress calculations
- Category total calculations
- Calculator operations
- Firebase path logic

Examples of tested functions include:

```text
validExpenseAmount_isAccepted
passwordWithSixCharacters_isAccepted
reportTotal_isCalculatedCorrectly
goalProgressPercentage_isCalculatedCorrectly
remainingCategoryBalance_isCalculatedCorrectly
calculatorAddition_isCorrect
firebaseExpensesPath_isUserSpecific
```

GitHub Actions helps demonstrate that testing was considered as part of the development process.

---

## Summary of Own Feature Implementations

The rubric requires two own feature implementations. The four added functions are grouped into two implementations as follows:

### Own Feature Implementation 1: Dashboard Spending Insights

- Monthly Summary Card
- Remaining Balance Per Category

### Own Feature Implementation 2: Budget Control and Quick Calculation Tools

- Set Category Limit
- Calculator

Together, these features improve PocketWize by making the dashboard more informative, helping users manage category budgets, and giving users a quick calculation tool inside the app.
