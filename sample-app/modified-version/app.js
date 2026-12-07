const SAMPLE_PRODUCTS = [
  { id: 1, name: "ProBook Laptop 15", category: "Electronics", price: 1199 },
  { id: 2, name: "Mechanical Keyboard", category: "Accessories", price: 129 },
  { id: 3, name: "Wireless Ergonomic Mouse", category: "Accessories", price: 59 },
  { id: 4, name: "4K UltraSharp Monitor", category: "Electronics", price: 449 },
  { id: 5, name: "USB-C Multiport Hub", category: "Accessories", price: 45 }
];

function getUsers() {
  const raw = localStorage.getItem("autoheal_sample_users");
  const defaults = [{ username: "testuser", email: "testuser@example.com", password: "password123" }];
  if (!raw) return defaults;
  try {
    return JSON.parse(raw);
  } catch {
    return defaults;
  }
}

function saveUser(user) {
  const users = getUsers();
  users.push(user);
  localStorage.setItem("autoheal_sample_users", JSON.stringify(users));
}

function getCart() {
  try {
    return JSON.parse(localStorage.getItem("autoheal_sample_cart") || "[]");
  } catch {
    return [];
  }
}

function addToCart(productId) {
  const product = SAMPLE_PRODUCTS.find(p => p.id === productId);
  if (!product) return;
  const cart = getCart();
  cart.push(product);
  localStorage.setItem("autoheal_sample_cart", JSON.stringify(cart));
}
