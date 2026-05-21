<?php
header('Content-Type: application/json; charset=utf-8');

if ($_SERVER["REQUEST_METHOD"] !== "POST") {
    http_response_code(405);
    echo json_encode(["ok" => false, "error" => "POST required"]);
    exit;
}

include_once __DIR__ . '/service/PositionService.php';
include_once __DIR__ . '/classe/Position.php';

$latitude             = $_POST['latitude']             ?? null;
$longitude            = $_POST['longitude']            ?? null;
$date_heure           = $_POST['date_heure']           ?? null;
$identifiant_appareil = $_POST['identifiant_appareil'] ?? null;

if ($latitude === null || $longitude === null || $date_heure === null || $identifiant_appareil === null) {
    http_response_code(400);
    echo json_encode(["ok" => false, "error" => "Donnees manquantes"]);
    exit;
}

try {
    $service = new PositionService();
    // Map Android field names → existing Position model (date_heure → date, identifiant_appareil → imei)
    $service->create(new Position(null, $latitude, $longitude, $date_heure, $identifiant_appareil));
    echo json_encode(["ok" => true, "ip" => $_SERVER['REMOTE_ADDR']]);
} catch (Exception $e) {
    http_response_code(500);
    echo json_encode(["ok" => false, "error" => $e->getMessage()]);
}
