import 'dart:convert';

import 'package:http/http.dart' as http;

import '../bridge/native_bridge.dart';
import 'service_model.dart';

abstract class ServiceApi {
  Future<List<ServiceItem>> list(String query);
  Future<ServiceItem> create(ServiceItem item);
  Future<ServiceItem> update(ServiceItem item);
  Future<ServiceItem> setActive(String id, bool active);
}

class HttpServiceApi implements ServiceApi {
  final NativeBridge bridge;
  final String baseUrl;

  HttpServiceApi(this.bridge, this.baseUrl);

  Future<Map<String, String>> _headers() async {
    final token = await bridge.getToken();
    return {
      'Authorization': 'Bearer $token',
      'Content-Type': 'application/json',
    };
  }

  Uri _uri(String path, [Map<String, String>? query]) {
    return Uri.parse('$baseUrl$path').replace(queryParameters: query);
  }

  dynamic _decode(http.Response response) {
    if (response.statusCode >= 400) {
      throw Exception('Server error ${response.statusCode}');
    }
    return jsonDecode(response.body);
  }

  @override
  Future<List<ServiceItem>> list(String query) async {
    final response = await http.get(
      _uri('services', {'page': '1', 'q': query}),
      headers: await _headers(),
    );
    final items = _decode(response)['items'] as List<dynamic>;
    return items
        .map((e) => ServiceItem.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  @override
  Future<ServiceItem> create(ServiceItem item) async {
    final response = await http.post(
      _uri('services'),
      headers: await _headers(),
      body: jsonEncode(item.toJson()),
    );
    return ServiceItem.fromJson(_decode(response));
  }

  @override
  Future<ServiceItem> update(ServiceItem item) async {
    final response = await http.put(
      _uri('services/${item.id}'),
      headers: await _headers(),
      body: jsonEncode(item.toJson()),
    );
    return ServiceItem.fromJson(_decode(response));
  }

  @override
  Future<ServiceItem> setActive(String id, bool active) async {
    final response = await http.patch(
      _uri('services/$id/active'),
      headers: await _headers(),
      body: jsonEncode({'active': active}),
    );
    return ServiceItem.fromJson(_decode(response));
  }
}

class MockServiceApi implements ServiceApi {
  final List<ServiceItem> _items = [
    const ServiceItem(
      id: 's-1',
      name: 'AC Repair',
      description: 'Diagnosis and repair of split and window units',
      price: 1500,
      active: true,
    ),
    const ServiceItem(
      id: 's-2',
      name: 'Deep Cleaning',
      description: 'Full home cleaning with equipment',
      price: 3200,
      active: true,
    ),
    const ServiceItem(
      id: 's-3',
      name: 'Plumbing',
      description: 'Leak fixing and pipe fitting',
      price: 900,
      active: false,
    ),
  ];

  @override
  Future<List<ServiceItem>> list(String query) async {
    final q = query.toLowerCase();
    return _items.where((e) => e.name.toLowerCase().contains(q)).toList();
  }

  @override
  Future<ServiceItem> create(ServiceItem item) async {
    final created = ServiceItem(
      id: 's-${_items.length + 1}',
      name: item.name,
      description: item.description,
      price: item.price,
      active: item.active,
    );
    _items.add(created);
    return created;
  }

  @override
  Future<ServiceItem> update(ServiceItem item) async {
    final index = _items.indexWhere((e) => e.id == item.id);
    _items[index] = item;
    return item;
  }

  @override
  Future<ServiceItem> setActive(String id, bool active) async {
    final index = _items.indexWhere((e) => e.id == id);
    _items[index] = _items[index].copyWith(active: active);
    return _items[index];
  }
}
