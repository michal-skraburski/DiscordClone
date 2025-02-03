import socket

clientsocket = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
clientsocket.connect(('localhost', 12345))
while (True):
    message = input("message: ")
    clientsocket.send(message.encode('utf-8'))