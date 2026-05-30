# PocketWize

## Assignment Information

**Module:** Programming 3C  
**Module Code:** PROG7313  
**Assessment:** POE Part 2

---

**Youtube Video:** https://youtu.be/aTUFAtZPaBY

---

## Group Members

- **ST10450571** — Erin Sarjoo — Group 2
- **ST10453511** — Moegammad Alexander — Group 2
- **ST10438433** — Caleb Forbes — Group 1
- **ST10367702** — Keeran Perumel — Group 3

---

PocketWize is an Android budgeting and expense-tracking application developed in Kotlin using Android Studio. The app helps users manage their spending by allowing them to create spending categories, record expenses, attach receipt photos, set monthly budget goals, and generate reports for selected date ranges.

The purpose of PocketWize is to make budgeting simple and practical by giving users a clear way to organise their expenses and monitor their monthly spending.

---

## Project Overview

PocketWize is designed for users who want to track their daily spending and manage their budget more effectively. The app uses a local RoomDB database, meaning user data is stored locally on the device. This allows the app to save and retrieve information such as users, categories, expenses, receipt photo references, and budget goals.

The app includes login and registration functionality so that each user can have their own saved categories, expenses, and budget goals.

---

## Technologies Used

- Kotlin
- Android Studio
- XML layouts
- RoomDB local database
- DAO database structure
- View Binding
- Coroutines
- GitHub
- GitHub Actions for automated testing

---

## Implemented Features

The current version of PocketWize includes the following implemented features:

- User registration
- User login
- User logout
- Session management
- Create spending categories
- View saved categories
- Add expense entries
- Select expense category
- Select expense date
- Select start time and end time
- Add expense description or purpose
- Attach a receipt photo to an expense
- Save expenses to RoomDB
- Set monthly minimum and maximum budget goals
- Select the month for budget goals
- View saved budget goal for a selected month
- Generate expense reports using a selected start and end date
- View total spending for a report period
- View number of expenses in a report period
- View category totals
- View all expenses within a selected period
- Download attached receipt photos from the report page
- Local unit tests
- Automated GitHub Actions testing workflow

---

## App Pages and Functionality

### 1. Login Page

The Login page is the first page the user sees when opening the app.

The user can enter their username and password to access the app. The app checks the entered details against the saved user records in the RoomDB database.

If the login details are correct, the user is taken to the Dashboard page. If the login details are incorrect, the app shows an error message.

Implemented on this page:

- Username input
- Password input
- Login button
- Create Account button
- Validation for empty username
- Validation for empty password
- Error message for invalid login details
- Navigation to the Register page
- Navigation to the Dashboard after successful login

---

### 2. Register Page

The Register page allows a new user to create an account.

The user enters a username and password. The app checks that the username is not empty, the password is not empty, and the password is at least four characters long. It also checks that the username does not already exist.

If the registration is successful, the new user is saved in the RoomDB database and the user is returned to the Login page.

Implemented on this page:

- Username input
- Password input
- Register button
- Back to Login button
- Validation for empty username
- Validation for empty password
- Validation for password length
- Validation for duplicate usernames
- Saves user account to RoomDB
- Returns to Login page after successful registration

---

### 3. Dashboard Page

The Dashboard page is the main menu of the app after login.

It welcomes the logged-in user and provides buttons to access the main app functions. The dashboard is simple and clean so that users can quickly choose what they want to do.

Implemented on this page:

- Displays logged-in username
- Create Category button
- Add Expense Entry button
- Set Budget Goals button
- View Reports button
- Log Out button
- Navigation to all main app pages
- Session logout functionality

Dashboard navigation:

- Create Category opens the Category page
- Add Expense Entry opens the Add Expense page
- Set Budget Goals opens the Budget Goals page
- View Reports opens the Reports page
- Log Out clears the user session and returns to the Login page

---

### 4. Create Category Page

The Create Category page allows the user to create spending categories.

Categories are used to organise expenses. Examples include Groceries, Transport, Entertainment, Food, Petrol, or Bills.

When the user saves a category, it is stored in the RoomDB database and displayed on the same page under saved categories.

Implemented on this page:

- Category name input
- Save Category button
- Back button
- Validation for empty category names
- Saves category to RoomDB
- Displays saved categories
- Shows saved categories as clean rounded cards
- Shows a message if no categories have been saved yet

---

### 5. Add Expense Page

The Add Expense page allows the user to record a spending entry.

The user enters an amount, selects a category, chooses a date, selects a start time and end time, enters a description, and can attach a receipt photo. The expense is then saved to the local RoomDB database.

Implemented on this page:

- Expense amount input
- Category dropdown
- Select Date button
- Select Start Time button
- Select End Time button
- Description or purpose input
- Attach Receipt Photo button
- Save Expense button
- Back button
- Validation for required expense fields
- Saves expense to RoomDB
- Saves selected category with the expense
- Saves selected date
- Saves selected start and end time
- Saves description
- Stores receipt photo URI if a photo is attached

Expense details saved include:

- User ID
- Category ID
- Amount
- Date
- Start time
- End time
- Description
- Receipt photo URI

---

### 6. Budget Goals Page

The Budget Goals page allows the user to set monthly budget limits.

The user selects a month and enters a minimum and maximum monthly goal. The saved goal is displayed on the page for the selected month.

This helps users plan how much they want to spend during a specific month.

Implemented on this page:

- Select Goal Month button
- Displays selected month
- Minimum monthly goal input
- Maximum monthly goal input
- Save Goals button
- Back button
- Saves monthly budget goal to RoomDB
- Displays saved goal for the selected month
- Allows the user to choose which month the goal belongs to

Budget goal details saved include:

- User ID
- Month
- Minimum goal amount
- Maximum goal amount

---

### 7. Reports Page

The Reports page allows the user to generate spending reports for a selected date range.

The user selects a start date and end date, then presses Generate Report. The app then retrieves expenses from RoomDB that fall within the selected period.

The report displays a summary, category totals, and all expenses within the selected period.

Implemented on this page:

- Select Start Date button
- Select End Date button
- Generate Report button
- Back button
- Report summary section
- Category totals section
- Expenses in selected period section
- Receipt download button for expenses that have photos attached

The report summary displays:

- Selected report period
- Number of expenses
- Total amount spent

The category totals section displays:

- Each category used during the selected period
- Total amount spent in each category

The expenses section displays:

- Date
- Category
- Amount
- Time range
- Description
- Receipt photo status
- Download Receipt button if a photo was attached

---

## Receipt Photo Functionality

PocketWize allows users to attach receipt photos when adding an expense.

When a receipt is attached, the app stores the photo URI with the expense record. On the Reports page, if an expense has a photo attached, a Download Receipt button is shown inside the expense block.

This allows the user to download the attached receipt photo to their device.

Implemented receipt features:

- Attach receipt photo when adding an expense
- Store receipt photo reference in RoomDB
- Display receipt photo status in reports
- Download receipt photo from the report page

---

## RoomDB Database Implementation

PocketWize uses RoomDB as the local database. This means that the app stores data locally on the Android device.

The database includes tables for:

- Users
- Categories
- Expenses
- Budget Goals

The app uses DAO files to insert and retrieve data from the database.

Implemented RoomDB structure:

- User model
- Category model
- Expense model
- BudgetGoal model
- CategoryTotal model
- UserDao
- CategoryDao
- ExpenseDao
- BudgetGoalDao
- PocketWizeDatabase class

RoomDB is used to store:

- Registered user accounts
- Saved categories
- Expense entries
- Receipt photo URIs
- Monthly budget goals
- Report data retrieved by date range

---

## Session Management

PocketWize includes session management so that the app knows which user is currently logged in.

The SessionManager stores the logged-in user ID and username. This allows the app to show the correct data for the current user.

Implemented session features:

- Save logged-in user ID
- Save logged-in username
- Check if a user is logged in
- Display username on the Dashboard
- Clear session when the user logs out

---

## Validation Implemented

The app includes validation to prevent incorrect or incomplete information from being saved.

Validation includes:

- Username cannot be empty
- Password cannot be empty
- Password must be at least four characters
- Duplicate usernames are not allowed
- Category name cannot be empty
- Expense amount must be entered
- Expense category must be selected
- Expense date must be selected
- Expense start time must be selected
- Expense end time must be selected
- Budget goal values must be entered
- Report start date must be selected
- Report end date must be selected
- Start date cannot be after end date

---

## Automated Testing

The project includes local unit tests using JUnit.

The tests cover important app logic such as:

- Valid expense amount
- Invalid zero expense amount
- Invalid negative expense amount
- Empty username validation
- Username trimming
- Password length validation
- Category name validation
- Budget goal validation
- Report total calculation
- Empty report total
- Date range validation

The project also includes a GitHub Actions workflow to automatically run tests when code is pushed to GitHub.

This helps confirm that the project still builds and that tests pass after changes are pushed.

---

## How to Run the App

To run PocketWize:

1. Open the project in Android Studio.
2. Wait for Gradle Sync to complete.
3. Select an emulator or connected Android device.
4. Click the Run button.
5. Register a new user account.
6. Log in using the created account.
7. Use the dashboard to access the app features.