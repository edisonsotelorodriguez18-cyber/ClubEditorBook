package com.clubeditor.books;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int REQ_GALLERY = 31;
    private static final int REQ_CAMERA = 32;
    private static final int REQ_LOCATION = 33;

    private LinearLayout content;
    private String role;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private Uri selectedImageUri;
    private byte[] selectedCameraBytes;
    private final String[] localImageLabels = {"Sin imagen", "Harry Potter Marauder", "Hunger Games Deluxe", "El Principito", "Dog man"};
    private final String[] localImageNames = {"", "harry_potter_marauder", "hunger_games_delux", "principito", "dog_man_1"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        role = getIntent().getStringExtra("role");
        if (role == null) role = "Comprador";

        if (FirebaseBootstrap.init(this)) {
            auth = FirebaseAuth.getInstance();
            db = FirebaseFirestore.getInstance();
            storage = FirebaseStorage.getInstance();
        }

        LinearLayout root = Ui.vertical(this);
        root.setBackgroundResource(R.drawable.screen_background);

        TextView header = Ui.text(this, "Club Editor", 30, android.graphics.Typeface.BOLD);
        header.setTextColor(android.graphics.Color.WHITE);
        header.setGravity(Gravity.CENTER);
        header.setBackgroundResource(R.drawable.header_purple);
        header.setPadding(0, Ui.dp(this, 22), 0, Ui.dp(this, 18));
        root.addView(header);

        root.addView(menu());

        ScrollView scrollView = new ScrollView(this);
        content = Ui.vertical(this);
        content.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 90));
        scrollView.addView(content);
        root.addView(scrollView, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        root.addView(bottomNavigation());
        setContentView(root);

        if ("Administrador".equals(role)) showAdminDashboard();
        else if ("Vendedor".equals(role)) showSellerProducts();
        else showBuyerHome();
    }

    private HorizontalScrollView menu() {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));

        String[] items;
        if ("Administrador".equals(role)) {
            items = new String[]{"Dashboard", "Usuarios", "Productos", "Ventas", "Futuras"};
        } else if ("Vendedor".equals(role)) {
            items = new String[]{"Productos", "Pedidos", "Perfil", "Futuras"};
        } else {
            items = new String[]{"Inicio", "Catálogo", "Detalle", "Carrito", "Pagos", "Perfil", "Futuras"};
        }

        for (String item : items) {
            Button button = Ui.button(this, item, R.drawable.btn_outline, Ui.PURPLE);
            button.setOnClickListener(v -> navigate(item));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(Ui.dp(this, 122), Ui.dp(this, 46));
            params.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            row.addView(button, params);
        }
        scroll.addView(row);
        return scroll;
    }

    private LinearLayout bottomNavigation() {
        LinearLayout nav = Ui.horizontal(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        nav.setBackgroundColor(android.graphics.Color.WHITE);

        String[] labels = "Comprador".equals(role)
                ? new String[]{"Inicio", "Catálogo", "Carrito", "Perfil"}
                : new String[]{"Panel", "Gestión", "Reportes", "Perfil"};

        for (String label : labels) {
            Button button = Ui.button(this, label, R.drawable.btn_purple, android.graphics.Color.WHITE);
            button.setTextSize(12);
            button.setOnClickListener(v -> navigate(label));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1);
            params.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
            nav.addView(button, params);
        }
        return nav;
    }

    private void navigate(String item) {
        if (item.equals("Futuras")) placeholder("Espacio para futuras pantallas", "Módulos reservados para cupones, reseñas, chat o estadísticas.");
        else if (item.equals("Dashboard") || item.equals("Panel")) {
            if ("Administrador".equals(role)) showAdminDashboard();
            else if ("Vendedor".equals(role)) showSellerProducts();
            else showBuyerHome();
        } else if (item.equals("Usuarios")) showUsers();
        else if (item.equals("Productos") || item.equals("Gestión")) showSellerProducts();
        else if (item.equals("Ventas") || item.equals("Reportes")) showSalesReport();
        else if (item.equals("Pedidos")) showOrders();
        else if (item.equals("Inicio")) showBuyerHome();
        else if (item.equals("Catálogo")) showCatalog();
        else if (item.equals("Detalle")) showDetail(null);
        else if (item.equals("Carrito")) showCart();
        else if (item.equals("Pagos")) showPayment();
        else if (item.equals("Perfil")) showProfile();
    }

    private void showAdminDashboard() {
        clear("Dashboard administrador");
        if (!firebaseReady()) return;
        addCard("Firebase conectado", "Auth, Firestore y Storage quedan listos para operar con datos reales.");
        db.collection("users").get().addOnSuccessListener(users ->
                db.collection("products").get().addOnSuccessListener(products ->
                        db.collection("orders").get().addOnSuccessListener(orders -> {
                            content.removeAllViews();
                            clear("Dashboard administrador");
                            addCard("Resumen general", "Usuarios: " + users.size() + "\nProductos: " + products.size() + "\nÓrdenes: " + orders.size());
                        })));
    }

    private void showUsers() {
        clear("Gestión de usuarios");
        if (!firebaseReady()) return;
        Button create = Ui.button(this, "Crear usuario", R.drawable.btn_purple, android.graphics.Color.WHITE);
        create.setOnClickListener(v -> userDialog(null));
        content.addView(create);

        db.collection("users").get().addOnSuccessListener(query -> {
            for (DocumentSnapshot doc : query.getDocuments()) {
                addActionCard(doc.getString("name"), "Correo: " + doc.getString("email") + "\nRol: " + doc.getString("role"), () -> userDialog(doc));
            }
        }).addOnFailureListener(e -> toast(e.getMessage()));
    }

    private void userDialog(DocumentSnapshot doc) {
        View form = getLayoutInflater().inflate(R.layout.dialog_user, null);
        EditText name = form.findViewById(R.id.userNameField);
        EditText email = form.findViewById(R.id.userEmailField);
        EditText phone = form.findViewById(R.id.userPhoneField);
        Spinner roleInput = form.findViewById(R.id.userRoleSpinner);
        roleInput.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"Comprador", "Vendedor", "Administrador"}));
        if (doc != null) {
            name.setText(doc.getString("name"));
            email.setText(doc.getString("email"));
            phone.setText(doc.getString("phone"));
            roleInput.setSelection(roleIndex(doc.getString("role")));
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(doc == null ? "Crear usuario" : "Editar usuario")
                .setView(form)
                .setPositiveButton("Guardar", null)
                .setNegativeButton("Cancelar", null)
                .setNeutralButton(doc == null ? "Cerrar" : "Eliminar", null)
                .create();
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                Map<String, Object> data = new HashMap<>();
                data.put("name", name.getText().toString());
                data.put("email", email.getText().toString());
                data.put("phone", phone.getText().toString());
                data.put("role", roleInput.getSelectedItem().toString());
                data.put("updatedAt", System.currentTimeMillis());
                String id = doc == null ? db.collection("users").document().getId() : doc.getId();
                db.collection("users").document(id).set(data)
                        .addOnSuccessListener(unused -> { dialog.dismiss(); showUsers(); })
                        .addOnFailureListener(e -> toast(e.getMessage()));
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                if (doc == null) dialog.dismiss();
                else db.collection("users").document(doc.getId()).delete()
                        .addOnSuccessListener(unused -> { dialog.dismiss(); showUsers(); })
                        .addOnFailureListener(e -> toast(e.getMessage()));
            });
        });
        dialog.show();
    }

    private void showSellerProducts() {
        clear("Panel de productos");
        if (!firebaseReady()) return;
        Button create = Ui.button(this, "Crear producto", R.drawable.btn_purple, android.graphics.Color.WHITE);
        create.setOnClickListener(v -> productDialog(null));
        content.addView(create);
        loadProducts(true);
    }

    private void showCatalog() {
        clear("Catálogo de productos");
        if (!firebaseReady()) return;
        loadProducts(false);
    }

    private void loadProducts(boolean editable) {
        db.collection("products").get().addOnSuccessListener(query -> {
            for (DocumentSnapshot doc : query.getDocuments()) {
                String body = doc.getString("description") + "\nPrecio: $" + doc.get("price") + "\nStock: " + doc.get("stock");
                addProductCard(doc.getString("name"), body, productImage(doc), () -> {
                    if (editable) productDialog(doc);
                    else showDetail(doc);
                });
            }
        }).addOnFailureListener(e -> toast(e.getMessage()));
    }

    private void productDialog(DocumentSnapshot doc) {
        selectedImageUri = null;
        selectedCameraBytes = null;
        View form = getLayoutInflater().inflate(R.layout.dialog_product, null);
        EditText name = form.findViewById(R.id.productNameField);
        EditText desc = form.findViewById(R.id.productDescriptionField);
        EditText price = form.findViewById(R.id.productPriceField);
        EditText stock = form.findViewById(R.id.productStockField);
        Spinner localImage = form.findViewById(R.id.productImageSpinner);
        Button gallery = form.findViewById(R.id.galleryButton);
        Button camera = form.findViewById(R.id.cameraButton);
        localImage.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, localImageLabels));
        if (doc != null) {
            name.setText(doc.getString("name"));
            desc.setText(doc.getString("description"));
            price.setText(String.valueOf(doc.get("price")));
            stock.setText(String.valueOf(doc.get("stock")));
            if (doc.getString("imageName") != null) {
                localImage.setSelection(localImageIndex(doc.getString("imageName")));
            }
        }
        gallery.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI), REQ_GALLERY));
        camera.setOnClickListener(v -> startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE), REQ_CAMERA));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(doc == null ? "Crear producto" : "Editar producto")
                .setView(form)
                .setPositiveButton("Guardar", null)
                .setNegativeButton("Cancelar", null)
                .setNeutralButton(doc == null ? "Cerrar" : "Eliminar", null)
                .create();
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> saveProduct(doc, name, desc, price, stock, localImage, dialog));
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                if (doc == null) dialog.dismiss();
                else db.collection("products").document(doc.getId()).delete()
                        .addOnSuccessListener(unused -> { dialog.dismiss(); showSellerProducts(); })
                        .addOnFailureListener(e -> toast(e.getMessage()));
            });
        });
        dialog.show();
    }

    private void saveProduct(DocumentSnapshot doc, EditText name, EditText desc, EditText price, EditText stock, Spinner localImage, AlertDialog dialog) {
        String id = doc == null ? db.collection("products").document().getId() : doc.getId();
        Map<String, Object> data = new HashMap<>();
        data.put("name", name.getText().toString());
        data.put("description", desc.getText().toString());
        data.put("price", parseDouble(price.getText().toString()));
        data.put("stock", parseLong(stock.getText().toString()));
        data.put("sellerId", currentUid());
        data.put("updatedAt", System.currentTimeMillis());
        data.put("imageName", localImageNames[localImage.getSelectedItemPosition()]);
        if (doc != null && doc.getString("imageUrl") != null) data.put("imageUrl", doc.getString("imageUrl"));

        if (selectedImageUri != null || selectedCameraBytes != null) {
            if (storage == null) {
                toast("Storage no disponible. Se guardara el producto sin imagen.");
                saveProductDoc(id, data, dialog);
                return;
            }

            StorageReference ref = storage.getReference().child("products/" + id + "_" + System.currentTimeMillis() + ".jpg");
            if (selectedImageUri != null) {
                ref.putFile(selectedImageUri).continueWithTask(task -> {
                            if (!task.isSuccessful() && task.getException() != null) throw task.getException();
                            return ref.getDownloadUrl();
                        })
                        .addOnSuccessListener(uri -> { data.put("imageUrl", uri.toString()); saveProductDoc(id, data, dialog); })
                        .addOnFailureListener(e -> {
                            toast("No se pudo subir imagen. Producto guardado sin imagen.");
                            saveProductDoc(id, data, dialog);
                        });
            } else {
                ref.putBytes(selectedCameraBytes).continueWithTask(task -> {
                            if (!task.isSuccessful() && task.getException() != null) throw task.getException();
                            return ref.getDownloadUrl();
                        })
                        .addOnSuccessListener(uri -> { data.put("imageUrl", uri.toString()); saveProductDoc(id, data, dialog); })
                        .addOnFailureListener(e -> {
                            toast("No se pudo subir imagen. Producto guardado sin imagen.");
                            saveProductDoc(id, data, dialog);
                        });
            }
        } else {
            saveProductDoc(id, data, dialog);
        }
    }

    private void saveProductDoc(String id, Map<String, Object> data, AlertDialog dialog) {
        db.collection("products").document(id).set(data)
                .addOnSuccessListener(unused -> { dialog.dismiss(); showSellerProducts(); })
                .addOnFailureListener(e -> toast(e.getMessage()));
    }

    private void showDetail(DocumentSnapshot product) {
        clear("Detalle de producto");
        if (product == null) {
            addCard("Selecciona un producto", "Entra al catálogo y toca un producto para ver su detalle.");
            return;
        }
        addProductCard(product.getString("name"), product.getString("description") + "\nPrecio: $" + product.get("price"), productImage(product), null);
        Button cart = Ui.button(this, "Agregar al carrito", R.drawable.btn_purple, android.graphics.Color.WHITE);
        cart.setOnClickListener(v -> addToCart(product));
        content.addView(cart);
    }

    private void addToCart(DocumentSnapshot product) {
        if (!firebaseReady() || currentUid().isEmpty()) return;
        Map<String, Object> data = new HashMap<>();
        data.put("productId", product.getId());
        data.put("name", product.getString("name"));
        data.put("price", product.get("price"));
        data.put("quantity", 1);
        data.put("imageUrl", product.getString("imageUrl"));
        data.put("imageName", product.getString("imageName"));
        data.put("createdAt", System.currentTimeMillis());
        db.collection("users").document(currentUid()).collection("cart").document(product.getId()).set(data)
                .addOnSuccessListener(unused -> toast("Producto agregado al carrito"))
                .addOnFailureListener(e -> toast(e.getMessage()));
    }

    private void showCart() {
        clear("Carrito de compras");
        if (!firebaseReady() || currentUid().isEmpty()) return;
        db.collection("users").document(currentUid()).collection("cart").get()
                .addOnSuccessListener(query -> {
                    double total = 0;
                    for (DocumentSnapshot doc : query.getDocuments()) {
                        total += parseDouble(String.valueOf(doc.get("price")));
                        addProductCard(doc.getString("name"), "Cantidad: " + doc.get("quantity") + "\nPrecio: $" + doc.get("price"), productImage(doc),
                                () -> db.collection("users").document(currentUid()).collection("cart").document(doc.getId()).delete()
                                        .addOnSuccessListener(unused -> showCart()));
                    }
                    addCard("Total", "$" + total);
                    Button buy = Ui.button(this, "Comprar y registrar orden", R.drawable.btn_purple, android.graphics.Color.WHITE);
                    buy.setOnClickListener(v -> createOrder());
                    content.addView(buy);
                }).addOnFailureListener(e -> toast(e.getMessage()));
    }

    private void createOrder() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            toast("Permite ubicación y vuelve a presionar Comprar");
            return;
        }
        db.collection("users").document(currentUid()).collection("cart").get().addOnSuccessListener(cart -> {
            List<Map<String, Object>> items = new ArrayList<>();
            double total = 0;
            for (DocumentSnapshot doc : cart.getDocuments()) {
                items.add(doc.getData());
                total += parseDouble(String.valueOf(doc.get("price")));
            }
            if (items.isEmpty()) {
                toast("El carrito está vacío");
                return;
            }
            Map<String, Object> order = new HashMap<>();
            order.put("buyerId", currentUid());
            order.put("items", items);
            order.put("total", total);
            order.put("status", "PENDIENTE_PAGO");
            order.put("createdAt", System.currentTimeMillis());
            order.put("deliveryLocation", getLocationMap());
            db.collection("orders").add(order).addOnSuccessListener(ref -> {
                for (DocumentSnapshot doc : cart.getDocuments()) doc.getReference().delete();
                toast("Orden creada: " + ref.getId());
                openPayment();
            }).addOnFailureListener(e -> toast(e.getMessage()));
        });
    }

    private void showPayment() {
        clear("Pasarela de pagos");
        addCard("Proveedor", "Se abre el checkout configurado en payment_checkout_url. Al volver, confirma la transacción para registrar el pago en Firestore.");
        Button open = Ui.button(this, "Abrir checkout", R.drawable.btn_purple, android.graphics.Color.WHITE);
        open.setOnClickListener(v -> openPayment());
        content.addView(open);
        Button confirm = Ui.button(this, "Confirmar transacción", R.drawable.btn_blue, android.graphics.Color.WHITE);
        confirm.setOnClickListener(v -> confirmLastOrder());
        content.addView(confirm);
    }

    private void confirmLastOrder() {
        db.collection("orders").whereEqualTo("buyerId", currentUid()).whereEqualTo("status", "PENDIENTE_PAGO").get()
                .addOnSuccessListener(query -> {
                    if (query.isEmpty()) toast("No hay órdenes pendientes");
                    else query.getDocuments().get(0).getReference().update("status", "PAGADA", "paidAt", System.currentTimeMillis())
                            .addOnSuccessListener(unused -> toast("Pago confirmado en Firestore"));
                }).addOnFailureListener(e -> toast(e.getMessage()));
    }

    private void showOrders() {
        clear("Historial de pedidos recibidos");
        if (!firebaseReady()) return;
        db.collection("orders").get().addOnSuccessListener(query -> {
            for (DocumentSnapshot doc : query.getDocuments()) {
                addCard("Orden " + doc.getId(), "Estado: " + doc.getString("status") + "\nTotal: $" + doc.get("total"));
            }
        }).addOnFailureListener(e -> toast(e.getMessage()));
    }

    private void showSalesReport() {
        clear("Reporte de ventas");
        if (!firebaseReady()) return;
        db.collection("orders").whereEqualTo("status", "PAGADA").get().addOnSuccessListener(query -> {
            double total = 0;
            for (DocumentSnapshot doc : query.getDocuments()) total += parseDouble(String.valueOf(doc.get("total")));
            addCard("Ventas pagadas", "Órdenes: " + query.size() + "\nTotal vendido: $" + total);
        }).addOnFailureListener(e -> toast(e.getMessage()));
    }

    private void showBuyerHome() {
        clear("Inicio comprador");
        addCard("Libros en promoción", "Explora el catálogo y agrega libros al carrito.");
        addCard("Entrega con ubicación", "Al comprar se capturará la ubicación para asociarla a la dirección de entrega.");
    }

    private void showProfile() {
        clear("Perfil de " + role.toLowerCase());
        if (!firebaseReady()) return;
        addCard("Cuenta", auth.getCurrentUser() == null ? "Sin sesión" : auth.getCurrentUser().getEmail());
        Button location = Ui.button(this, "Capturar ubicación de entrega", R.drawable.btn_blue, android.graphics.Color.WHITE);
        location.setOnClickListener(v -> saveProfileLocation());
        content.addView(location);
        Button logout = Ui.button(this, "Cerrar sesión", R.drawable.btn_purple, android.graphics.Color.WHITE);
        logout.setOnClickListener(v -> {
            auth.signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
        content.addView(logout);
    }

    private void saveProfileLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        Map<String, Object> location = getLocationMap();
        db.collection("users").document(currentUid()).update("deliveryLocation", location)
                .addOnSuccessListener(unused -> toast("Ubicación guardada"))
                .addOnFailureListener(e -> toast(e.getMessage()));
    }

    private Map<String, Object> getLocationMap() {
        Map<String, Object> data = new HashMap<>();
        LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        Location location = null;
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            location = manager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (location == null) location = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        }
        data.put("lat", location == null ? 0 : location.getLatitude());
        data.put("lng", location == null ? 0 : location.getLongitude());
        data.put("capturedAt", System.currentTimeMillis());
        return data;
    }

    private void openPayment() {
        Intent intent = new Intent(this, PaymentActivity.class);
        intent.putExtra("url", getString(R.string.payment_checkout_url));
        startActivity(intent);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == REQ_GALLERY) {
            selectedImageUri = data.getData();
            selectedCameraBytes = null;
            toast("Imagen de galería seleccionada. Presiona Guardar.");
        } else if (requestCode == REQ_CAMERA) {
            Bitmap bitmap = (Bitmap) data.getExtras().get("data");
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output);
            selectedCameraBytes = output.toByteArray();
            selectedImageUri = null;
            toast("Foto capturada. Presiona Guardar.");
        }
    }

    private void clear(String title) {
        content.removeAllViews();
        TextView heading = Ui.text(this, title, 28, android.graphics.Typeface.BOLD);
        heading.setTextColor(Ui.PURPLE);
        content.addView(heading);
        TextView divider = Ui.text(this, "................................................", 18, android.graphics.Typeface.NORMAL);
        divider.setTextColor(Ui.PURPLE);
        content.addView(divider);
    }

    private void addCard(String title, String body) {
        addActionCard(title, body, null);
    }

    private void addProductCard(String title, String body, String imageRef, Runnable action) {
        LinearLayout card = Ui.vertical(this);
        card.setBackgroundResource(R.drawable.card_white);
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));

        if (imageRef != null && !imageRef.trim().isEmpty()) {
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            card.addView(image, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 180)));
            int localImageRes = localImageRes(imageRef);
            if (localImageRes != 0) {
                image.setImageResource(localImageRes);
            } else {
                loadImage(image, imageRef);
            }
        }

        TextView t = Ui.text(this, title == null ? "Sin título" : title, 20, android.graphics.Typeface.BOLD);
        TextView b = Ui.text(this, body == null ? "" : body, 16, android.graphics.Typeface.NORMAL);
        Ui.margin(this, t, 0, 10, 0, 0);
        card.addView(t);
        card.addView(b);
        if (action != null) card.setOnClickListener(v -> action.run());
        Ui.margin(this, card, 0, 12, 0, 0);
        content.addView(card);
    }

    private void addActionCard(String title, String body, Runnable action) {
        LinearLayout card = Ui.vertical(this);
        card.setBackgroundResource(R.drawable.card_white);
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        TextView t = Ui.text(this, title == null ? "Sin título" : title, 20, android.graphics.Typeface.BOLD);
        TextView b = Ui.text(this, body == null ? "" : body, 16, android.graphics.Typeface.NORMAL);
        card.addView(t);
        card.addView(b);
        if (action != null) card.setOnClickListener(v -> action.run());
        Ui.margin(this, card, 0, 12, 0, 0);
        content.addView(card);
    }

    private void loadImage(ImageView imageView, String imageUrl) {
        new Thread(() -> {
            try {
                InputStream input = new URL(imageUrl).openStream();
                Bitmap bitmap = BitmapFactory.decodeStream(input);
                runOnUiThread(() -> imageView.setImageBitmap(bitmap));
            } catch (Exception ignored) {
                runOnUiThread(() -> imageView.setImageResource(R.drawable.ic_book_logo));
            }
        }).start();
    }

    private String productImage(DocumentSnapshot doc) {
        String imageName = doc.getString("imageName");
        if (imageName != null && !imageName.trim().isEmpty()) return imageName;
        return doc.getString("imageUrl");
    }

    private int localImageIndex(String imageName) {
        for (int i = 0; i < localImageNames.length; i++) {
            if (localImageNames[i].equals(imageName)) return i;
        }
        return 0;
    }

    private int localImageRes(String imageName) {
        if ("harry_potter_marauder".equals(imageName)) return R.drawable.harry_potter_marauder;
        if ("hunger_games_delux".equals(imageName)) return R.drawable.hunger_games_delux;
        if ("principito".equals(imageName)) return R.drawable.principito;
        if ("dog_man_1".equals(imageName)) return R.drawable.dog_man_1;
        return 0;
    }

    private int roleIndex(String roleName) {
        if ("Vendedor".equals(roleName)) return 1;
        if ("Administrador".equals(roleName)) return 2;
        return 0;
    }

    private EditText input(String hint, String value) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setText(value == null ? "" : value);
        editText.setSingleLine(false);
        editText.setBackgroundResource(R.drawable.card_white);
        return editText;
    }

    private void placeholder(String title, String body) {
        clear(title);
        addCard("Módulo reservado", body);
    }

    private boolean firebaseReady() {
        if (auth == null || db == null || storage == null) {
            FirebaseBootstrap.init(this);
            return false;
        }
        return true;
    }

    private String currentUid() {
        return auth != null && auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : "";
    }

    private double parseDouble(String value) {
        try { return Double.parseDouble(value.replace("$", "").replace(",", "").trim()); }
        catch (Exception e) { return 0; }
    }

    private long parseLong(String value) {
        try { return Long.parseLong(value.trim()); }
        catch (Exception e) { return 0; }
    }

    private void toast(String text) {
        Toast.makeText(this, text == null ? "Operación no completada" : text, Toast.LENGTH_LONG).show();
    }
}
