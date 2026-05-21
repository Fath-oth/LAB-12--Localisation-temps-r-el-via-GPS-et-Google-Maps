<?php
include_once __DIR__ . '/service/PositionService.php';

header('Content-Type: application/json; charset=utf-8');
$cs = new PositionService();
echo json_encode(["positions" => $cs->getAll()]);