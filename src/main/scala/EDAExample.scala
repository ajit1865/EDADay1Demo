
import akka.actor.{Actor, ActorRef, ActorSystem, Props}

// Messages (Events)

// Event: Order placed
case class OrderPlaced(orderId: String, email: String, items: Map[String, Int])
// Event: Send an email
case class SendEmail(orderId: String, email: String)
// Event: Update inventory for an order
case class UpdateInventory(orderId: String, items: Map[String, Int])

// ====================
// Producer (Order Service)
// ====================
class OrderService(broker: ActorRef) extends Actor {
  def receive: Receive = {
    case order: OrderPlaced =>
      println(s"[I am OrderService] ==> Order placed: ${order.orderId}")
      // Send event to broker
      broker ! order
  }
}

// ====================
// Event Broker
// ====================
class EventBroker(emailService: ActorRef, inventoryService: ActorRef) extends Actor {
  def receive: Receive = {
    case OrderPlaced(orderId, email, items) =>
      println(s"[I am EventBroker] ==> Broadcasting OrderPlaced for $orderId")
      emailService ! SendEmail(orderId, email)
      inventoryService ! UpdateInventory(orderId, items)
  }
}

// ====================
// Consumer 1 (Email Service)
// ====================
class EmailService extends Actor {
  def receive: Receive = {
    case SendEmail(orderId, email) =>
      println(s"[I am EmailService] ==> Sending email to $email for Order ID $orderId")
  }
}

// ====================
// Consumer 2 (Inventory Service)
// ====================
class InventoryService extends Actor {
  // Simulated inventory
  var stock: Map[String, Int] = Map(
    "Maggie" -> 10,
    "KitKat" -> 5,
    "Pepsi" -> 3
  )

  def receive: Receive = {
    case UpdateInventory(orderId, items) =>
      println(s"[I am InventoryService] ==> Updating inventory for Order ID $orderId")

      items.foreach { case (itemId, qty) =>
        val currentStock = stock.getOrElse(itemId, 0)

        if (currentStock >= qty) {
          stock = stock.updated(itemId, currentStock - qty)
          println(s"✅ Stock updated for $itemId: $currentStock -> ${currentStock - qty}")
        } else {
          println(s"❌ Not enough stock for $itemId! Requested: $qty, Available: $currentStock")
        }
      }

      println(s"Our Current Stock is : $stock")
  }
}

// ====================
// Main App
// ====================
object EDAExample extends App {
  val system = ActorSystem("EDA-System")

  val emailService = system.actorOf(Props[EmailService](), "emailService")
  val inventoryService = system.actorOf(Props[InventoryService](), "inventoryService")
  val broker = system.actorOf(Props(new EventBroker(emailService, inventoryService)), "broker")
  val orderService = system.actorOf(Props(new OrderService(broker)), "orderService")

  // Simulate orders
  println()
  println()
  orderService ! OrderPlaced("ORD123", "customer1@example.com", Map("Maggie" -> 4, "KitKat" -> 1))
  orderService ! OrderPlaced("ORD124", "customer2@example.com", Map("Pepsi" -> 2, "KitKat" -> 3))
  orderService ! OrderPlaced("ORD125", "customer3@example.com", Map("Maggie" -> 15))
}
