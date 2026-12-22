# 🍔 FoodEase: Food Ordering System

An Android food ordering app that uses location services to show nearby restaurants. Users can browse menus, manage a cart and place orders, while restaurant admins manage their food and orders.

<!-- SCREENSHOTS: upload images to the repo (e.g. a "screenshots" folder) and replace the lines below -->
<!--
<p align="center">
  <img src="screenshots/home.png" width="230" alt="Home screen" />
  <img src="screenshots/menu.png" width="230" alt="Restaurant menu" />
  <img src="screenshots/cart.png" width="230" alt="Cart" />
</p>
-->

## ✨ Features

**Customers**
- Register and log in with token-based authentication
- See nearby restaurants on a map using location services, with route directions
- Browse restaurant menus and food items with images
- Add items to a cart, update quantities and place orders
- View order history and manage their profile

**Restaurant admins**
- Add, edit and remove food items, including images
- View and manage incoming orders

**Super admin**
- Manage restaurants across the platform

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Android app | Kotlin, XML layouts, RecyclerView, Material Components |
| Networking | Retrofit, OkHttp, Gson |
| Maps & location | MapLibre, OSRM routing |
| Images | Coil |
| Backend | Spring Boot REST API |
| Database | SQL Server |

## 🏗️ How It Works

```
Android app (Kotlin)  ──REST API──▶  Spring Boot backend  ──▶  SQL Server
        │
        └── MapLibre + OSRM for maps, nearby restaurants and routes
```

This repository contains the **Android app**. It talks to a Spring Boot backend through REST APIs, with an auth interceptor attaching the user's token to each request.

## 🚀 Running the App

1. Clone the repository:
   ```bash
   git clone https://github.com/iwanuowi/FoodEase.git
   ```
2. Open the project in **Android Studio**.
3. Start the Spring Boot backend so the app has an API to connect to.
4. Set your backend address in `local.properties` (in the project root):
   ```properties
   API_BASE_URL=http://YOUR_IP_ADDRESS:8080/
   ```
   > On the Android emulator, use `http://10.0.2.2:8080/` to reach a backend running on your computer.
5. Sync Gradle and run the app on an emulator or device (Android 7.0 / API 24 or higher).

## 📚 What I Learned

- Designing and integrating REST APIs between an Android frontend and a Spring Boot backend
- Implementing authentication, role-based screens (customer, admin, super admin) and order processing
- Working with maps, location permissions and routing on Android
- Debugging API, authentication, database and frontend/backend integration issues

## 👤 Author

**Ivan Owi**: [GitHub](https://github.com/iwanuowi) · [LinkedIn](https://www.linkedin.com/in/ivan-owi-212909343/)
