class ServiceItem {
  final String id;
  final String name;
  final String description;
  final double price;
  final bool active;

  const ServiceItem({
    required this.id,
    required this.name,
    required this.description,
    required this.price,
    required this.active,
  });

  factory ServiceItem.fromJson(Map<String, dynamic> json) {
    return ServiceItem(
      id: json['id'] as String,
      name: json['name'] as String,
      description: json['description'] as String? ?? '',
      price: (json['price'] as num).toDouble(),
      active: json['active'] as bool,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'id': id,
      'name': name,
      'description': description,
      'price': price,
      'active': active,
    };
  }

  ServiceItem copyWith({
    String? name,
    String? description,
    double? price,
    bool? active,
  }) {
    return ServiceItem(
      id: id,
      name: name ?? this.name,
      description: description ?? this.description,
      price: price ?? this.price,
      active: active ?? this.active,
    );
  }
}
